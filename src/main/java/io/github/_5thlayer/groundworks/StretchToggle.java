// SPDX-FileCopyrightText: 2026 5thlayer
// SPDX-License-Identifier: MIT

package io.github._5thlayer.groundworks;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import org.jspecify.annotations.Nullable;

/**
 * The Stretch Toggle (ADR 0015): whether a player has the {@linkplain Stretches Stretch} on, off
 * until they press its key. The Stretch asks this one question of everything it does, so while it is
 * off no click is a Stretch's, whichever Consumer's item is held, and a stretch already on the stack
 * is paused: left as it is and counted as none. Whether an item stretches doesn't depend on it, so
 * while it is off the item is still previewed, and {@link Rotate} and {@link Raise} still move its
 * single placements.
 *
 * <p>The player's own computer remembers it, in the client config. The server decides the click, so
 * the client tells it by {@link StretchTogglePayload} on joining and on each press, and it takes a
 * player as off until told. Each side keeps players by their id, which a respawn and a change of
 * dimension leave alone, and nothing of it is saved with the world.
 */
public final class StretchToggle {

    // A set for each side, since a single-player game runs both in one process, each on its own thread.
    private static final Set<UUID> ON_FOR_THE_SERVER = new HashSet<>();
    private static final Set<UUID> ON_FOR_THE_CLIENT = new HashSet<>();

    private StretchToggle() {
    }

    /** Whether this player has the Stretch on, as this side knows it: never for no player. */
    public static boolean isOn(@Nullable Player player) {
        return player != null && onSideOf(player).contains(player.getUUID());
    }

    /**
     * Switches the Stretch on or off for this player, on the side the player is on. A Consumer's
     * game tests call it on the server, where a test player, who has no key to press, is off.
     * On the client it changes only what the preview draws: the key tells the server as well.
     */
    public static void set(Player player, boolean on) {
        if (on) {
            onSideOf(player).add(player.getUUID());
        } else {
            onSideOf(player).remove(player.getUUID());
        }
    }

    private static Set<UUID> onSideOf(Player player) {
        return player.level().isClientSide() ? ON_FOR_THE_CLIENT : ON_FOR_THE_SERVER;
    }

    /** A player who left is off until their client says otherwise on joining again. */
    static void onLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        set(event.getEntity(), false);
    }
}
