/**
 * Copyright (c) 2026 SpektrSoyuz. All rights reserved.
 */
package com.spektrsoyuz.skills.skill;

import com.spektrsoyuz.skills.SkillsPlugin;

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
