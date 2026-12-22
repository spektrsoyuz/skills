/**
 * Copyright (c) 2026 SpektrSoyuz. All rights reserved.
 */
package com.spektrsoyuz.skills.config;

import com.spektrsoyuz.configadapter.config.Config;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;
import org.spongepowered.configurate.objectmapping.ConfigSerializable;
import org.spongepowered.configurate.objectmapping.meta.Comment;

import java.util.HashMap;
import java.util.Map;

/**
 * Config class for the 'skills' config.
 *
 * @since 1.0.0
 */
@Getter
@Setter
@Accessors(fluent = true)
@ConfigSerializable
public class SkillsConfig extends Config {

    private MiningConfig mining = new MiningConfig();

    @Getter
    @Setter
    @Accessors(fluent = true)
    @ConfigSerializable
    public static class MiningConfig {

        private Map<String, Double> values = new HashMap<>(Map.of(
                "stone", 15.0,
                "coal_ore", 400.0,
                "iron_ore", 900.0
        ));

    }

    @Getter
    @Setter
    @Accessors(fluent = true)
    @ConfigSerializable
    public static class WoodcuttingConfig {

        private Map<String, Double> values = new HashMap<>(Map.of(
                "oak_log", 75.0,
                "spruce_log", 80.0,
                "birch_log", 90.0
        ));

    }

}
