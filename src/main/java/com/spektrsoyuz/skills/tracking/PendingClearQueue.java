/**
 * Copyright (c) 2026 SpektrSoyuz. All rights reserved.
 */
package com.spektrsoyuz.skills.tracking;

import com.spektrsoyuz.skills.SkillsPlugin;
import lombok.RequiredArgsConstructor;
import org.bukkit.World;

import java.util.UUID;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * Thread-safe queue for deferring block-tracking clears until drained on the main thread.
 *
 * @since 1.0.0
 */
@RequiredArgsConstructor
public final class PendingClearQueue {

    private final SkillsPlugin plugin;
    private final ConcurrentLinkedQueue<BlockCoord> queue = new ConcurrentLinkedQueue<>();

    // Enqueues a block coordinate for clearing; safe from async edit threads
    public void enqueue(final UUID worldId,
                        final int x,
                        final int y,
                        final int z) {
        this.queue.add(new BlockCoord(worldId, x, y, z));
    }

    // Drains up to maxPerDrain entries and clears them in the tracker; call on main thread
    public void drain(final PlacedBlockTracker tracker,
                      final int maxPerDrain) {
        int processed = 0;
        BlockCoord coord;

        // Cap work per drain so large edits do not cause tick spikes
        while (processed < maxPerDrain && (coord = this.queue.poll()) != null) {
            processed++;

            final World world = this.plugin.getServer().getWorld(coord.worldId());
            if (world == null) {
                continue;
            }

            tracker.setPlayerPlacedAt(world, coord.x(), coord.y(), coord.z(), false);
        }
    }

    private record BlockCoord(UUID worldId,
                              int x,
                              int y,
                              int z) {
    }

}