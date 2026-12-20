/**
 * Copyright (c) 2026 SpektrSoyuz. All rights reserved.
 */
package com.spektrsoyuz.skills.controller;

import com.spektrsoyuz.skills.SkillsPlugin;
import com.spektrsoyuz.skills.model.skill.Skill;
import com.spektrsoyuz.skills.model.skill.SkillStrategy;
import com.spektrsoyuz.skills.model.skill.strategy.DefaultSkillStrategy;
import com.spektrsoyuz.skills.model.skill.strategy.MiningSkillStrategy;
import lombok.RequiredArgsConstructor;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Controller class for skills.
 *
 * @since 1.0.0
 */
@RequiredArgsConstructor
public final class SkillController {

    private final SkillsPlugin plugin;
    private final Map<Skill, SkillStrategy> strategyMap = new HashMap<>();

    private SkillStrategy defaultStrategy;

    // Initializes the controller
    public void init() {
        // Register strategies
        this.strategyMap.put(Skill.MINING, new MiningSkillStrategy(this.plugin));

        this.defaultStrategy = new DefaultSkillStrategy(this.plugin);
        this.strategyMap.put(Skill.DEFAULT, this.defaultStrategy);
    }

    // Returns a strategy for a given type
    public SkillStrategy getStrategy(final Skill skill) {
        final var strategy = this.strategyMap.get(skill);

        if (strategy != null) {
            // Return the strategy
            return strategy;
        }

        this.plugin.getComponentLogger().warn("No strategy exists for skill '{}', using default", skill);

        // Return the default strategy
        return this.defaultStrategy;
    }

    // Returns a list of all strategies
    public List<SkillStrategy> getStrategies() {
        return List.copyOf(this.strategyMap.values());
    }

    // Returns a type from a string
    public Skill fromString(final String value) {
        try {
            return Skill.valueOf(value);
        } catch (final IllegalArgumentException e) {
            this.plugin.getComponentLogger().warn("No skill exists for '{}', using default", value);

            // Return default type
            return Skill.DEFAULT;
        }
    }

}
