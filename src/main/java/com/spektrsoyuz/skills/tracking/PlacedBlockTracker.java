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

import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tracks player-placed blocks persisted to the Chunk PDC.
 *
 * @since 1.0.0
 */
@RequiredArgsConstructor
public final class PlacedBlockTracker {

    private final SkillsPlugin plugin;
    private final Map<ChunkKey, ConcurrentHashMap<Integer, SectionEntry>> cache = new ConcurrentHashMap<>();

    // Returns whether the given block is marked as player-placed
    public boolean isPlayerPlaced(final Block block) {
        final SectionEntry entry = this.section(block, false);
        if (entry == null) {
            return false;
        }

        final int bit = this.bitIndex(block);

        synchronized (entry.lock) {
            return (entry.data[bit >>> 3] & (1 << (bit & 7))) != 0;
        }
    }

    // Sets or clears the player-placed bit for a block
    public void setPlayerPlaced(final Block block,
                                final boolean placed) {
        final SectionEntry entry = this.section(block, placed);
        if (entry == null) {
            return;
        }

        final int bit = this.bitIndex(block);
        final int mask = 1 << (bit & 7);

        synchronized (entry.lock) {
            if (placed) {
                entry.data[bit >>> 3] |= (byte) mask;
            } else {
                // Invert mask so only this block's bit is zeroed.
                entry.data[bit >>> 3] &= (byte) ~mask;
            }
            entry.dirty = true;
        }
    }

    // Clears the player-placed bit for a block
    public void clearPlayerPlaced(final Block block) {
        this.setPlayerPlaced(block, false);
    }

    // Sets or clears a block's flag by coordinates if its chunk is loaded
    public void setPlayerPlacedAt(final World world,
                                  final int x,
                                  final int y,
                                  final int z,
                                  final boolean placed) {
        final int chunkX = x >> 4;
        final int chunkZ = z >> 4;

        if (!(world.isChunkLoaded(chunkX, chunkZ))) {
            return;
        }

        this.setPlayerPlaced(world.getChunkAt(chunkX, chunkZ).getBlock(x & 15, y, z & 15), placed);
    }

    // Hydrates cached section bitsets from a chunk's PDC
    public void loadChunk(final Chunk chunk) {
        final String expectedNs = this.plugin.getName().toLowerCase(Locale.ROOT);
        final PersistentDataContainer pdc = chunk.getPersistentDataContainer();
        final ConcurrentHashMap<Integer, SectionEntry> sections = new ConcurrentHashMap<>();

        for (final NamespacedKey key : pdc.getKeys()) {
            if (!(key.getNamespace().equals(expectedNs))
                    || !(key.getKey().startsWith(Constants.TRACKER_KEY_PREFIX))) {
                continue;
            }

            try {
                // Parse signed section Y to support negative build heights
                final int sectionY = Integer.parseInt(key.getKey().substring(Constants.TRACKER_KEY_PREFIX.length()));
                final byte[] data = pdc.get(key, PersistentDataType.BYTE_ARRAY);

                if (data != null && data.length == Constants.TRACKER_SECTION_BYTES) {
                    sections.put(sectionY, new SectionEntry(data.clone(), false));
                }
            } catch (NumberFormatException ignored) {
                // Ignore unrelated keys
            }
        }

        final ChunkKey key = ChunkKey.from(chunk);

        if (sections.isEmpty()) {
            this.cache.remove(key);
        } else {
            this.cache.put(key, sections);
        }
    }

    // Flushes dirty sections to PDC and removes the chunk from the cache
    public void saveAndUnloadChunk(final Chunk chunk) {
        final ConcurrentHashMap<Integer, SectionEntry> sections = this.cache.remove(ChunkKey.from(chunk));
        if (sections == null) {
            return;
        }

        final PersistentDataContainer pdc = chunk.getPersistentDataContainer();

        for (Map.Entry<Integer, SectionEntry> entryMap : sections.entrySet()) {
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

            final NamespacedKey key = new NamespacedKey(
                    this.plugin, Constants.TRACKER_KEY_PREFIX + entryMap.getKey());

            if (this.isAllZero(snapshot)) {
                pdc.remove(key);
            } else {
                pdc.set(key, PersistentDataType.BYTE_ARRAY, snapshot);
            }
        }
    }

    // Resolves a cached section entry, lazily creating chunk/section maps when requested
    private SectionEntry section(final Block block,
                                 final boolean create) {
        final int sectionY = Math.floorDiv(block.getY(), 16);
        final ChunkKey chunkKey = ChunkKey.from(block.getChunk());
        final ConcurrentHashMap<Integer, SectionEntry> sections = create
                ? this.cache.computeIfAbsent(chunkKey, _ -> new ConcurrentHashMap<>())
                : this.cache.get(chunkKey);

        if (sections == null) {
            return null;
        }

        return create
                ? sections.computeIfAbsent(sectionY,
                key -> new SectionEntry(new byte[Constants.TRACKER_SECTION_BYTES], true))
                : sections.get(sectionY);
    }

    // Packs local (x, y, z) into a 0..4095 section bit index
    private int bitIndex(final Block block) {
        return ((block.getY() & 15) << 8) | ((block.getZ() & 15) << 4) | (block.getX() & 15);
    }

    // Returns true if every byte in the bitset is zero
    private boolean isAllZero(final byte[] data) {
        for (byte b : data) {
            if (b != 0) {
                return false;
            }
        }
        return true;
    }

    private static final class SectionEntry {
        final Object lock = new Object();
        final byte[] data;
        boolean dirty;

        // Creates a section entry with its bitset and initial dirty state
        SectionEntry(final byte[] data,
                     final boolean dirty) {
            this.data = data;
            this.dirty = dirty;
        }
    }

    private record ChunkKey(UUID worldId,
                            int x,
                            int z) {
        // Creates a cache key from a chunk's world UUID and coordinates
        static ChunkKey from(final Chunk chunk) {
            return new ChunkKey(chunk.getWorld().getUID(), chunk.getX(), chunk.getZ());
        }
    }
}