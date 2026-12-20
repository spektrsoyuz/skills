/**
 * Copyright (c) 2026 SpektrSoyuz. All rights reserved.
 */
package com.spektrsoyuz.skills.utils;

import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.kyori.adventure.text.minimessage.tag.standard.StandardTags;

/**
 * Utility class for message formatting.
 *
 * @since 1.0.0
 */
public final class FormatUtils {

    // Parses all tags
    public static final MiniMessage UNRESTRICTED = MiniMessage.miniMessage();

    // Parses visual tags only
    public static final MiniMessage STANDARD = MiniMessage.builder()
            .tags(TagResolver.builder()
                    .resolver(StandardTags.color())
                    .resolver(StandardTags.decorations(TextDecoration.BOLD))
                    .resolver(StandardTags.decorations(TextDecoration.UNDERLINED))
                    .resolver(StandardTags.decorations(TextDecoration.ITALIC))
                    .resolver(StandardTags.decorations(TextDecoration.STRIKETHROUGH))
                    .resolver(StandardTags.gradient())
                    .resolver(StandardTags.rainbow())
                    .resolver(StandardTags.pride())
                    .build())
            .build();

    // Parses no tags
    public static final MiniMessage BASIC = MiniMessage.builder()
            .tags(TagResolver.empty())
            .build();

    // Returns an TextColor from a string name or hex code
    public static TextColor getColorFromString(final String string) {
        if (string == null || string.isEmpty()) {
            return null;
        }

        // Check for a standard Minecraft color name
        final NamedTextColor namedColor = NamedTextColor.NAMES.value(string.toLowerCase());
        if (namedColor != null) {
            return namedColor;
        }

        // Fallback to hex parsing
        return TextColor.fromHexString(string);
    }

    // Constructor
    private FormatUtils() {
        throw new UnsupportedOperationException("This class cannot be instantiated.");
    }

}
