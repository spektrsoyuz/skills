/**
 * Copyright (c) 2026 SpektrSoyuz. All rights reserved.
 */
package com.spektrsoyuz.skills;

import com.spektrsoyuz.skills.controller.*;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import lombok.Getter;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Main class.
 *
 * @since 1.0.0
 */
public final class SkillsPlugin extends JavaPlugin {

    @Getter
    private final ConfigController configController = new ConfigController(this);
    @Getter
    private final SkillController skillController = new SkillController(this);

    // Called when this plugin is enabled
    @Override
    public void onEnable() {
        this.configController.init();

        this.skillController.init();

        this.registerCommands();
        this.registerListeners();
    }

    // Called when this plugin is disabled
    @Override
    public void onDisable() {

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

    }

}