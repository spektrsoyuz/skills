/**
 * Copyright (c) 2026 SpektrSoyuz. All rights reserved.
 */
package com.spektrsoyuz.skills;

import java.util.Locale;

/**
 * Class for plugin-wide constants.
 *
 * @since 1.0.0
 */
public final class Constants {

    public static final Locale DEFAULT_LOCALE = Locale.US;

    // Config paths
    public static final String CONFIG_PRIMARY = "config.conf";

    // Tracker
    public static final String TRACKER_KEY_PREFIX = "placed_s_";
    public static final int TRACKER_SECTION_BYTES = 512;
    public static final String FALLING_BLOCK_KEY = "falling_player_placed";
    public static final int TRACKER_DRAIN_BATCH_SIZE = 4096;
    public static final long TRACKER_DRAIN_INTERVAL_MS = 500L;

    // Constructor
    private Constants() {
        throw new UnsupportedOperationException("This class cannot be instantiated.");
    }

}
