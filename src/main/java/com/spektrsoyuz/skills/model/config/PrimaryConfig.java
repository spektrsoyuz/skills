/**
 * Copyright (c) 2026 SpektrSoyuz. All rights reserved.
 */
package com.spektrsoyuz.skills.model.config;

import com.spektrsoyuz.configadapter.config.Config;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;
import org.spongepowered.configurate.objectmapping.ConfigSerializable;
import org.spongepowered.configurate.objectmapping.meta.Comment;

/**
 * Config class for the primary config.
 *
 * @since 1.0.0
 */
@Getter
@Setter
@Accessors(fluent = true)
@ConfigSerializable
public class PrimaryConfig extends Config {

    @Comment("Default locale for localized messages")
    private String defaultLocale = "en-US";

    @Comment("Command prefix for localized messages")
    private String prefix = "<color:#f6bd60>Skills</color> <white>»</white>";

}
