/**
 * Copyright (c) 2026 SpektrSoyuz. All rights reserved.
 */
package com.spektrsoyuz.skills.command;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;
import com.spektrsoyuz.skills.SkillsPlugin;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import lombok.RequiredArgsConstructor;

/**
 * Command class for the /example command.
 *
 * @since 1.0.0
 */
@RequiredArgsConstructor
public final class ExampleCommand {

    private final SkillsPlugin plugin;

    // Registers the command
    public void register(final Commands registrar) {

    }

    // Executes the command
    private int execute(final CommandContext<CommandSourceStack> ctx) {

        return Command.SINGLE_SUCCESS;
    }

}
