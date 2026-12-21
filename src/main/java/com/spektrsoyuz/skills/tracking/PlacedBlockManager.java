/**
 * Copyright (c) 2026 SpektrSoyuz. All rights reserved.
 */
package com.spektrsoyuz.skills.tracking;

import com.spektrsoyuz.skills.Constants;
import com.spektrsoyuz.skills.SkillsPlugin;
import lombok.RequiredArgsConstructor;
import org.bukkit.Chunk;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * Manages cached per-section bitsets, dirty-flag Chunk PDC persistence, queued clears,
 * and Folia region-safe operations for player-placed blocks.
 *
 * @since 1.0.0
 */
@RequiredArgsConstructor
public final class PlacedBlockManager {

    private final SkillsPlugin plugin;
    private final Map<ChunkKey, ConcurrentHashMap<Integer, SectionEntry>> cache = new ConcurrentHashMap<>();
    private final ConcurrentLinkedQueue<BlockCoord> pendingClears = new ConcurrentLinkedQueue<>();

    // Drains all remaining queued clears and schedules region-safe flushes for loaded chunks
    public void shutdown() {
        this.flushPendingClears(Integer.MAX_VALUE);

        for (final World world : this.plugin.getServer().getWorlds()) {
            for (final Chunk chunk : world.getLoadedChunks()) {
                this.saveChunkRegionSafe(chunk);
            }
        }
    }

    // Returns whether the given block is marked as player-placed without allocating sections
    public boolean isPlayerPlaced(final Block block) {
        final SectionEntry entry = this.getSection(block, false);
        if (entry == null) {
            return false;
        }

        final int bit = this.bitIndex(block);

        // Lock per section so concurrent bit mutations cannot tear reads
        synchronized (entry.lock) {
            return (entry.data[bit >>> 3] & (1 << (bit & 7))) != 0;
        }
    }

    // Sets or clears the player-placed bit for a block in its cached section bitset
    public void setPlayerPlaced(final Block block,
                                final boolean placed) {
        final SectionEntry entry = this.getSection(block, placed);
        if (entry == null) {
            return;
        }

        final int bit = this.bitIndex(block);
        final int mask = 1 << (bit & 7);

        synchronized (entry.lock) {
            if (placed) {
                entry.data[bit >>> 3] |= (byte) mask;
            } else {
                // Invert the mask so only this block's bit is cleared
                entry.data[bit >>> 3] &= (byte) ~mask;
            }
            entry.dirty = true;
        }
    }

    // Clears the player-placed flag for a block without allocating a missing section
    public void clearPlayerPlaced(final Block block) {
        this.setPlayerPlaced(block, false);
    }

    // Enqueues a coordinate to be cleared later; safe from async or off-region threads
    public void enqueueClear(final UUID worldId,
                             final int x,
                             final int y,
                             final int z) {
        this.pendingClears.add(new BlockCoord(worldId, x, y, z));
    }

    // Drains up to maxPerDrain queued clears and dispatches each onto its owning Folia region
    public void flushPendingClears(final int maxPerDrain) {
        int processed = 0;
        BlockCoord coord;

        // Cap work per drain so massive pastes/edits do not stall a region tick
        while (processed < maxPerDrain && (coord = this.pendingClears.poll()) != null) {
            processed++;

            final World world = this.plugin.getServer().getWorld(coord.worldId());
            if (world == null) {
                continue;
            }

            // Bind to a final local so the lambda captures this iteration's coordinate
            final BlockCoord target = coord;

            this.runOnRegion(world, target.x() >> 4, target.z() >> 4, () ->
                    this.clearPlayerPlaced(world.getBlockAt(target.x(), target.y(), target.z())));
        }
    }

    // Updates a block's player-placed flag on the Folia region owning its chunk
    public void setPlayerPlacedRegionSafe(final World world,
                                          final int x,
                                          final int y,
                                          final int z,
                                          final boolean placed) {
        this.runOnRegion(world, x >> 4, z >> 4, () ->
                this.setPlayerPlaced(world.getBlockAt(x, y, z), placed));
    }

    // Hydrates all valid section bitsets from a chunk's PDC into the in-memory cache
    public void loadChunk(final Chunk chunk) {
        final PersistentDataContainer pdc = chunk.getPersistentDataContainer();
        final ConcurrentHashMap<Integer, SectionEntry> sections = new ConcurrentHashMap<>();
        final String prefix = this.plugin.getTrackerKeyPrefix().getKey();

        for (final NamespacedKey key : pdc.getKeys()) {
            if (!key.getNamespace().equals(this.plugin.getTrackerKeyPrefix().getNamespace())
                    || !key.getKey().startsWith(prefix)) {
                continue;
            }
            try {
                // Parse signed section Y to support negative build heights.
                final int sectionY = Integer.parseInt(key.getKey().substring(prefix.length()));
                final byte[] data = pdc.get(key, PersistentDataType.BYTE_ARRAY);

                if (data != null && data.length == Constants.TRACKER_SECTION_BYTES) {
                    // Clone to detach cached bytes from any PDC backing buffer.
                    sections.put(sectionY, new SectionEntry(data.clone(), false));
                }
            } catch (final NumberFormatException ignored) {
                // Ignore unrelated keys sharing the prefix.
            }
        }

        final ChunkKey chunkKey = this.chunkKeyFrom(chunk);

        if (sections.isEmpty()) {
            this.cache.remove(chunkKey);
        } else {
            this.cache.put(chunkKey, sections);
        }
    }

    // Flushes dirty sections to PDC and removes the chunk from the cache
    public void saveAndUnloadChunk(final Chunk chunk) {
        final ConcurrentHashMap<Integer, SectionEntry> sections = this.cache.remove(this.chunkKeyFrom(chunk));

        if (sections != null) {
            this.writeDirtySectionsToPdc(chunk, sections);
        }
    }

    // Flushes dirty sections for a loaded chunk on its owning Folia region
    public void saveChunkRegionSafe(final Chunk chunk) {
        final World world = chunk.getWorld();
        final int chunkX = chunk.getX();
        final int chunkZ = chunk.getZ();

        this.runOnRegion(world, chunkX, chunkZ, () -> {
            if (!(chunk.isLoaded())) {
                return;
            }

            final ConcurrentHashMap<Integer, SectionEntry> sections = this.cache.get(this.chunkKeyFrom(chunk));

            if (sections != null) {
                this.writeDirtySectionsToPdc(chunk, sections);
            }
        });
    }

    // Executes an action immediately if owned by the current Folia region, or schedules a hop
    private void runOnRegion(final World world,
                             final int chunkX,
                             final int chunkZ,
                             final Runnable action) {
        if (this.plugin.getServer().isOwnedByCurrentRegion(world, chunkX, chunkZ)) {
            if (world.isChunkLoaded(chunkX, chunkZ)) {
                action.run();
            }
            return;
        }

        this.plugin.getServer().getRegionScheduler().execute(this.plugin, world, chunkX, chunkZ, () -> {
            if (world.isChunkLoaded(chunkX, chunkZ)) {
                action.run();
            }
        });
    }

    // Snapshots and writes only dirty section bitsets to PDC, removing all-zero entries
    private void writeDirtySectionsToPdc(final Chunk chunk,
                                         final ConcurrentHashMap<Integer, SectionEntry> sections) {
        final PersistentDataContainer pdc = chunk.getPersistentDataContainer();

        for (final Map.Entry<Integer, SectionEntry> entryMap : sections.entrySet()) {
            final SectionEntry entry = entryMap.getValue();
            final byte[] snapshot;

            // Snapshot and clear dirty atomically under the section lock
            synchronized (entry.lock) {
                if (!(entry.dirty)) {
                    continue;
                }

                snapshot = entry.data.clone();
                entry.dirty = false;
            }

            final NamespacedKey key = this.sectionKey(entryMap.getKey());

            if (this.isAllZero(snapshot)) {
                pdc.remove(key);
            } else {
                pdc.set(key, PersistentDataType.BYTE_ARRAY, snapshot);
            }
        }
    }

    // Resolves a cached section entry, lazily creating chunk/section maps when requested
    private SectionEntry getSection(final Block block,
                                    final boolean createIfMissing) {
        final int sectionY = Math.floorDiv(block.getY(), 16);
        final ChunkKey chunkKey = this.chunkKeyFrom(block.getChunk());

        ConcurrentHashMap<Integer, SectionEntry> sections = this.cache.get(chunkKey);

        if (sections == null) {
            if (!(createIfMissing)) {
                return null;
            }

            sections = new ConcurrentHashMap<>();
            final ConcurrentHashMap<Integer, SectionEntry> existing = this.cache.putIfAbsent(chunkKey, sections);

            if (existing != null) {
                sections = existing;
            }
        }

        SectionEntry entry = sections.get(sectionY);

        if (entry == null && createIfMissing) {
            // Newly allocated sections start dirty so they persist if not cleared before unload
            entry = new SectionEntry(new byte[Constants.TRACKER_SECTION_BYTES], true);
            final SectionEntry existingEntry = sections.putIfAbsent(sectionY, entry);

            if (existingEntry != null) {
                entry = existingEntry;
            }
        }

        return entry;
    }

    // Builds the PDC key for a signed chunk section Y index using the registered prefix
    private NamespacedKey sectionKey(final int sectionY) {
        return new NamespacedKey(this.plugin, this.plugin.getTrackerKeyPrefix().getKey() + sectionY);
    }

    // Packs local (x, y, z) coordinates into a 0..4095 section bit index
    private int bitIndex(final Block block) {
        return ((block.getY() & 15) << 8) | ((block.getZ() & 15) << 4) | (block.getX() & 15);
    }

    // Returns true if every byte in the bitset array is zero
    private boolean isAllZero(final byte[] data) {
        for (final byte b : data) {
            if (b != 0) {
                return false;
            }
        }
        return true;
    }

    // Builds a cache key from a Bukkit chunk
    private ChunkKey chunkKeyFrom(final Chunk chunk) {
        return new ChunkKey(chunk.getWorld().getUID(), chunk.getX(), chunk.getZ());
    }

    private record BlockCoord(UUID worldId,
                              int x,
                              int y,
                              int z) {
    }

    private static final class SectionEntry {
        final Object lock = new Object();
        final byte[] data;
        boolean dirty;

        // Creates a section entry with its bitset and initial dirty flag
        SectionEntry(final byte[] data,
                     final boolean dirty) {
            this.data = data;
            this.dirty = dirty;
        }
    }

    private record ChunkKey(UUID worldId,
                            int x,
                            int z) {
    }
}