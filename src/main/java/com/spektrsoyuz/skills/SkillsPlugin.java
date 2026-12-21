/**
 * Copyright (c) 2026 SpektrSoyuz. All rights reserved.
 */
package com.spektrsoyuz.skills;

import com.spektrsoyuz.skills.config.ConfigManager;
import com.spektrsoyuz.skills.listener.BlockXpListener;
import com.spektrsoyuz.skills.skill.SkillManager;
import com.spektrsoyuz.skills.tracking.PlacedBlockManager;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import io.papermc.paper.threadedregions.scheduler.AsyncScheduler;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import lombok.Getter;
import org.bukkit.NamespacedKey;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.concurrent.TimeUnit;

/**
 * Main class.
 *
 * @since 1.0.0
 */

public final class SkillsPlugin extends JavaPlugin {

    // Manager classes
    @Getter
    private ConfigManager configManager;
    @Getter
    private SkillManager skillManager;
    @Getter
    private PlacedBlockManager placedBlockManager;

    // Tasks
    @Getter
    private ScheduledTask clearDrainTask;

    // Keys
    @Getter
    private NamespacedKey trackerKeyPrefix;
    @Getter
    private NamespacedKey fallingBlockKey;

    // Called when this plugin is enabled
    @Override
    public void onEnable() {
        this.configManager = new ConfigManager(this);
        this.configManager.init();

        this.skillManager = new SkillManager(this);
        this.skillManager.init();

        this.placedBlockManager = new PlacedBlockManager(this);

        this.registerCommands();
        this.registerListeners();
        this.registerTasks();
        this.registerKeys();
    }

    // Called when this plugin is disabled
    @Override
    public void onDisable() {
        if (this.clearDrainTask != null) {
            this.clearDrainTask.cancel();
            this.clearDrainTask = null;
        }

        if (this.placedBlockManager != null) {
            this.placedBlockManager.shutdown();
        }
    }

    // Registers commands
    private void registerCommands() {
        this.getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, event -> {
            final Commands registrar = event.registrar();

            // new ExampleCommand(this).register(registrar);
        });
    }

    // Registers listeners
    private void registerListeners() {
        new BlockXpListener(this).register();
    }

    // Register tasks
    private void registerTasks() {
        final AsyncScheduler asyncScheduler = this.getServer().getAsyncScheduler();

        this.clearDrainTask = asyncScheduler.runAtFixedRate(
                this,
                _ -> this.placedBlockManager.flushPendingClears(Constants.TRACKER_DRAIN_BATCH_SIZE),
                Constants.TRACKER_DRAIN_INTERVAL_MS,
                Constants.TRACKER_DRAIN_INTERVAL_MS,
                TimeUnit.MILLISECONDS
        );
    }

    // Register keys
    private void registerKeys() {
        this.trackerKeyPrefix = new NamespacedKey(this, Constants.TRACKER_KEY_PREFIX);
        this.fallingBlockKey = new NamespacedKey(this, Constants.FALLING_BLOCK_KEY);
    }

}