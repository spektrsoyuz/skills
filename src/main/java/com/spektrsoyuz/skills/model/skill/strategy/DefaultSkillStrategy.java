/**
 * Copyright (c) 2026 SpektrSoyuz. All rights reserved.
 */
package com.spektrsoyuz.skills.model.skill.strategy;

import com.spektrsoyuz.skills.SkillsPlugin;
import com.spektrsoyuz.skills.model.skill.Skill;
import com.spektrsoyuz.skills.model.skill.SkillStrategy;

/**
 * Strategy for the {@code Skill.DEFAULT} origin.
 *
 * @since 1.0.0
 */
public final class DefaultSkillStrategy extends SkillStrategy {

    // Constructor
    public DefaultSkillStrategy(final SkillsPlugin plugin) {
        // Call super constructor
        super(plugin, Skill.DEFAULT);
    }

}
