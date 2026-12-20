/**
 * Copyright (c) 2026 SpektrSoyuz. All rights reserved.
 */
package com.spektrsoyuz.skills.model.skill.strategy;

import com.spektrsoyuz.skills.SkillsPlugin;
import com.spektrsoyuz.skills.model.skill.Skill;
import com.spektrsoyuz.skills.model.skill.SkillStrategy;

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
