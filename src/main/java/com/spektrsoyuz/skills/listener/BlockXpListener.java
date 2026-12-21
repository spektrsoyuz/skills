/**
 * Copyright (c) 2026 SpektrSoyuz. All rights reserved.
 */
package com.spektrsoyuz.skills.listener;

import com.spektrsoyuz.skills.SkillsPlugin;
import com.spektrsoyuz.skills.tracking.PlacedBlockManager;
import lombok.RequiredArgsConstructor;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.FallingBlock;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockFormEvent;
import org.bukkit.event.block.BlockPistonExtendEvent;
import org.bukkit.event.block.BlockPistonRetractEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityChangeBlockEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.event.world.ChunkUnloadEvent;
import org.bukkit.event.world.StructureGrowEvent;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Handles Folia chunk tracking lifecycle, exploit-prevention flags, falling-block PDC handoff,
 * and skill XP eligibility checks.
 *
 * @since 1.0.0
 */
@RequiredArgsConstructor
public final class BlockXpListener implements Listener {

    private final SkillsPlugin plugin;

    // Registers the listener
    public void register() {
        this.plugin.getServer().getPluginManager().registerEvents(this, this.plugin);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onChunkLoad(final ChunkLoadEvent event) {
        // Hydrates cached tracking bitsets when a chunk loads
        this.plugin.getPlacedBlockManager().loadChunk(event.getChunk());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onChunkUnload(final ChunkUnloadEvent event) {
        // Flushes dirty bitsets and evicts the chunk cache on unload
        this.plugin.getPlacedBlockManager().saveAndUnloadChunk(event.getChunk());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBlockPlace(final BlockPlaceEvent event) {
        // Marks survival-placed blocks so they cannot award skill XP later
        if (event.getPlayer().getGameMode() == GameMode.CREATIVE) {
            return;
        }

        this.plugin.getPlacedBlockManager().setPlayerPlaced(event.getBlockPlaced(), true);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBlockBreak(final BlockBreakEvent event) {
        // Clears player-placed flags on break and evaluates skill XP only for natural blocks
        if (event.getPlayer().getGameMode() == GameMode.CREATIVE) {
            return;
        }

        final Block block = event.getBlock();
        final PlacedBlockManager manager = this.plugin.getPlacedBlockManager();

        if (manager.isPlayerPlaced(block)) {
            manager.clearPlayerPlaced(block);
            return;
        }

        final int xp = this.skillXpFor(block.getType());

        if (xp > 0) {
            // Route player-facing skill XP updates through the player's Folia entity scheduler
            event.getPlayer().getScheduler().run(this.plugin, _ -> {
                // TODO Delegate to SkillController / SkillManager here.
                event.getPlayer().sendMessage("you earned " + xp);
            }, null);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBlockForm(final BlockFormEvent event) {
        // Clears stale tracking flags when blocks form naturally
        this.plugin.getPlacedBlockManager().clearPlayerPlaced(event.getBlock());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onStructureGrow(final StructureGrowEvent event) {
        // Clears stale tracking flags on blocks overwritten by trees or huge mushrooms
        final PlacedBlockManager manager = this.plugin.getPlacedBlockManager();

        for (final BlockState state : event.getBlocks()) {
            manager.clearPlayerPlaced(state.getBlock());
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onEntityExplode(final EntityExplodeEvent event) {
        // Clears tracking flags for blocks destroyed by entity explosions
        this.clearExploded(event.blockList());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBlockExplode(final BlockExplodeEvent event) {
        // Clears tracking flags for blocks destroyed by block explosions
        this.clearExploded(event.blockList());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPistonExtend(final BlockPistonExtendEvent event) {
        // Shifts player-placed flags forward when a piston extends
        this.shiftBlocks(
                event.getBlocks(),
                event.getDirection().getModX(),
                event.getDirection().getModY(),
                event.getDirection().getModZ()
        );
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPistonRetract(final BlockPistonRetractEvent event) {
        // Shifts player-placed flags when a sticky piston retracts blocks.
        this.shiftBlocks(
                event.getBlocks(),
                event.getDirection().getModX(),
                event.getDirection().getModY(),
                event.getDirection().getModZ()
        );
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onEntityChangeBlock(final EntityChangeBlockEvent event) {
        // Transfers player-placed flags between chunk sections and FallingBlock entity PDC
        if (event.getEntityType() != EntityType.FALLING_BLOCK
                || !(event.getEntity() instanceof final FallingBlock fallingBlock)) {
            return;
        }

        final PlacedBlockManager manager = this.plugin.getPlacedBlockManager();
        final Block block = event.getBlock();
        final NamespacedKey key = this.plugin.getFallingBlockKey();
        final PersistentDataContainer entityPdc = fallingBlock.getPersistentDataContainer();

        if (event.getTo() == Material.AIR) {
            // Lift-off: copy the block bit onto the entity and clear the origin
            if (manager.isPlayerPlaced(block)) {
                entityPdc.set(key, PersistentDataType.BYTE, (byte) 1);
                manager.clearPlayerPlaced(block);
            } else {
                entityPdc.remove(key);
            }
            return;
        }

        // Landing: re-apply the entity flag to the destination block bitset
        final Byte flag = entityPdc.get(key, PersistentDataType.BYTE);
        manager.setPlayerPlaced(block, flag != null && flag == (byte) 1);
    }

    // Clears tracking flags for every block affected by an explosion
    private void clearExploded(final List<Block> blocks) {
        final PlacedBlockManager manager = this.plugin.getPlacedBlockManager();

        for (final Block block : blocks) {
            manager.clearPlayerPlaced(block);
        }
    }

    // Snapshots piston-shifted flags, clears sources, and updates destinations region-safely
    private void shiftBlocks(final List<Block> blocks,
                             final int dx,
                             final int dy,
                             final int dz) {
        final PlacedBlockManager manager = this.plugin.getPlacedBlockManager();
        final Map<Block, Boolean> snapshot = new HashMap<>(blocks.size());

        for (final Block block : blocks) {
            snapshot.put(block, manager.isPlayerPlaced(block));
        }

        for (final Block block : blocks) {
            manager.clearPlayerPlaced(block);
        }

        for (final Map.Entry<Block, Boolean> entry : snapshot.entrySet()) {
            if (entry.getValue()) {
                final Block dest = entry.getKey().getRelative(dx, dy, dz);

                manager.setPlayerPlacedRegionSafe(
                        dest.getWorld(), dest.getX(), dest.getY(), dest.getZ(), true);
            }
        }
    }

    // Returns base skill XP for a material, or 0 if untracked
    private int skillXpFor(final Material type) {
        return switch (type) {
            case STONE, DEEPSLATE -> 1;
            case COAL_ORE, DEEPSLATE_COAL_ORE -> 5;
            case IRON_ORE, DEEPSLATE_IRON_ORE, COPPER_ORE, DEEPSLATE_COPPER_ORE -> 10;
            case GOLD_ORE, DEEPSLATE_GOLD_ORE, REDSTONE_ORE, DEEPSLATE_REDSTONE_ORE -> 15;
            case DIAMOND_ORE, DEEPSLATE_DIAMOND_ORE, EMERALD_ORE, DEEPSLATE_EMERALD_ORE -> 30;
            default -> 0;
        };
    }
}