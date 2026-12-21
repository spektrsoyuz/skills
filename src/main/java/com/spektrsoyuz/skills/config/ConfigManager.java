/**
 * Copyright (c) 2026 SpektrSoyuz. All rights reserved.
 */
package com.spektrsoyuz.skills.config;

import com.spektrsoyuz.skills.SkillsPlugin;
import com.spektrsoyuz.skills.Constants;
import com.spektrsoyuz.configadapter.locale.Messages;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;

import java.util.Locale;

/**
 * Manager class for config files.
 *
 * @since 1.0.0
 */
@RequiredArgsConstructor
public final class ConfigManager {

    private final SkillsPlugin plugin;

    @Getter
    private PrimaryConfig primaryConfig;

    @Getter
    private Messages messages;

    // Initializes the manager
    public void init() {
        this.primaryConfig = com.spektrsoyuz.configadapter.config.ConfigManager.create(this.plugin, Constants.CONFIG_PRIMARY, PrimaryConfig.class, config -> {
            config.saveDefaults();
            config.load();
        });

        this.messages = new Messages(this.plugin);
        this.messages.addPlaceholder(Placeholder.parsed("prefix", this.primaryConfig.prefix()));
        this.messages.addLocale(Locale.US);
        this.messages.addLocale(Locale.GERMANY);
    }

}
