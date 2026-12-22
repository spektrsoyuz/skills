/**
 * Copyright (c) 2026 SpektrSoyuz. All rights reserved.
 */
package com.spektrsoyuz.skills.skill;

import com.spektrsoyuz.skills.SkillsPlugin;
import com.spektrsoyuz.skills.util.FormatUtils;
import lombok.Getter;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import org.bukkit.Material;

import java.util.Locale;

/**
 * Abstract strategy for a {@link Skill}.
 *
 * @since 1.0.0
 */
public abstract class SkillStrategy {

    protected final SkillsPlugin plugin;

    @Getter
    protected final Skill skill;

    // Constructor
    public SkillStrategy(final SkillsPlugin plugin,
                         final Skill skill) {
        this.plugin = plugin;
        this.skill = skill;
    }

    // Returns the name of the skill
    public Component getName(final Locale locale) {
        return this.plugin.getConfigManager().getMessages().getComponent(
                locale,
                "skill." + this.skill.key() + ".name",
                FormatUtils.UNRESTRICTED
        );
    }

    // Returns the description of the skill
    public Component getDescription(final Locale locale) {
        return Component.join(JoinConfiguration.newlines(), this.plugin.getConfigManager().getMessages().getComponents(
                locale,
                "skill." + this.skill.key() + ".description",
                FormatUtils.UNRESTRICTED
        ));
    }

}
