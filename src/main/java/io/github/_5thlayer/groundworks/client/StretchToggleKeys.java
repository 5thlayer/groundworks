// SPDX-FileCopyrightText: 2026 5thlayer
// SPDX-License-Identifier: MIT

package io.github._5thlayer.groundworks.client;

import com.mojang.blaze3d.platform.InputConstants;
import io.github._5thlayer.groundworks.StretchToggle;
import io.github._5thlayer.groundworks.StretchTogglePayload;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.client.settings.KeyModifier;
import org.lwjgl.glfw.GLFW;

/**
 * The key for the Stretch Toggle ({@code N}), in the game only and whatever is held. A press
 * switches it here, for the preview, remembers it in the {@linkplain GroundworksClientConfig client
 * config}, tells the server, which decides the click, and says on the action bar which way it went.
 * On joining, the remembered state is taken up here and told to the server.
 */
final class StretchToggleKeys {

    private static final KeyMapping TOGGLE_STRETCH = new KeyMapping("key.groundworks.toggle_stretch",
            KeyConflictContext.IN_GAME, KeyModifier.NONE, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_N, GroundworksClient.KEYS);

    private StretchToggleKeys() {
    }

    static void onRegisterKeys(RegisterKeyMappingsEvent event) {
        event.register(TOGGLE_STRETCH);
    }

    static void onLoggingIn(ClientPlayerNetworkEvent.LoggingIn event) {
        tell(event.getPlayer(), GroundworksClientConfig.STRETCH.get());
    }

    static void onClientTick(ClientTickEvent.Post event) {
        LocalPlayer player = Minecraft.getInstance().player;
        while (TOGGLE_STRETCH.consumeClick()) {
            if (player == null) {
                continue;
            }
            boolean on = !StretchToggle.isOn(player);
            tell(player, on);
            GroundworksClientConfig.STRETCH.set(on);
            GroundworksClientConfig.STRETCH.save();
            player.sendOverlayMessage(Component.translatable(
                    on ? "message.groundworks.stretch_on" : "message.groundworks.stretch_off"));
        }
    }

    /** Both sides at once, so the preview and the click agree. */
    private static void tell(LocalPlayer player, boolean on) {
        StretchToggle.set(player, on);
        ClientPacketDistributor.sendToServer(new StretchTogglePayload(on));
    }
}
