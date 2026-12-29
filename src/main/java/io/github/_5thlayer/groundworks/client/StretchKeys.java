// SPDX-FileCopyrightText: 2026 5thlayer
// SPDX-License-Identifier: MIT

package io.github._5thlayer.groundworks.client;

import java.util.Optional;

import com.mojang.blaze3d.platform.InputConstants;
import io.github._5thlayer.groundworks.StretchPayload;
import io.github._5thlayer.groundworks.Stretches;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.client.settings.KeyModifier;
import org.lwjgl.glfw.GLFW;

/**
 * The Stretch's key ({@code N}), in the game only. A press only tells the server where it aims; the
 * stretch being drawn comes back on the synced stack, and the preview redraws from it.
 */
final class StretchKeys {

    private static final KeyMapping STRETCH = new KeyMapping(Stretches.KEY,
            KeyConflictContext.IN_GAME, KeyModifier.NONE, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_N, GroundworksClient.KEYS);

    private StretchKeys() {
    }

    static void onRegisterKeys(RegisterKeyMappingsEvent event) {
        event.register(STRETCH);
    }

    static void onClientTick(ClientTickEvent.Post event) {
        while (STRETCH.consumeClick()) {
            press(Minecraft.getInstance().hitResult);
        }
    }

    /** Aimed at an entity, a press is neither at a block nor in the air, so it says nothing. */
    private static void press(HitResult aim) {
        if (Minecraft.getInstance().player == null || aim == null || aim.getType() == HitResult.Type.ENTITY) {
            return;
        }
        Optional<BlockHitResult> aimed = aim instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK
                ? Optional.of(hit) : Optional.empty();
        ClientPacketDistributor.sendToServer(new StretchPayload(aimed));
    }
}
