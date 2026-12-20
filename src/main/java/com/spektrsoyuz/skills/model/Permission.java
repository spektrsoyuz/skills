/**
 * Copyright (c) 2026 SpektrSoyuz. All rights reserved.
 */
package com.spektrsoyuz.skills.model;

import org.bukkit.permissions.Permissible;

/**
 * Model enum for a player permission.
 *
 * @since 1.0.0
 */
public enum Permission {

    // Command permissions
    COMMAND_EXAMPLE("basics.command.example");

    final String node;

    // Constructor
    Permission(final String node) {
        this.node = node;
    }

    // Returns the permission node
    public String node() {
        return this.node;
    }

    // Returns whether the permissible has this permission
    public boolean has(final Permissible permissible) {
        return permissible.hasPermission(this.node);
    }

}
