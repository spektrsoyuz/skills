/**
 * Copyright (c) 2026 SpektrSoyuz. All rights reserved.
 */
package com.spektrsoyuz.skills.model.skill;

/**
 * Model enum that represents a skill.
 *
 * @since 1.0.0
 */
public enum Skill {

    DEFAULT("default"),
    MINING("mining");

    private final String key;

    // Constructor
    Skill(final String key) {
        this.key = key;
    }

    // Returns the key
    public String key() {
        return key;
    }

}
