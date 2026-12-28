// SPDX-FileCopyrightText: 2026 5thlayer
// SPDX-License-Identifier: MIT

package io.github._5thlayer.groundworks.client;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Groundworks' client config, {@code groundworks-client.toml} in the game's {@code config}: what
 * the player's own computer remembers across worlds and servers.
 */
final class GroundworksClientConfig {

    static final ModConfigSpec SPEC;

    /** The Stretch Toggle as the player last left it, read on joining and written on each press. */
    static final ModConfigSpec.BooleanValue STRETCH;

    static {
        var builder = new ModConfigSpec.Builder();
        STRETCH = builder
                .comment("Whether the Stretch is on: a sneak-click with an item that stretches starts one rather than",
                        "placing the block. Toggle Stretch switches it in the game; an edit here is read on joining a world.")
                .define("stretch", false);
        SPEC = builder.build();
    }

    private GroundworksClientConfig() {
    }
}
