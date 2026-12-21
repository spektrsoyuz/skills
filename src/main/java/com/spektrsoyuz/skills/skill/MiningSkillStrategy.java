/**
 * Copyright (c) 2026 SpektrSoyuz. All rights reserved.
 */
package com.spektrsoyuz.skills.skill;

import com.spektrsoyuz.skills.SkillsPlugin;

/**
 * Strategy for the {@code Skill.MINING} origin.
 *
 * @since 1.0.0
 */
public final class MiningSkillStrategy extends SkillStrategy {

    // Constructor
    public MiningSkillStrategy(final SkillsPlugin plugin) {
        // Call super constructor
        super(plugin, Skill.MINING);
    }

}
