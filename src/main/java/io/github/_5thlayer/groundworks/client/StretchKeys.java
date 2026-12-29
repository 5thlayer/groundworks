// SPDX-FileCopyrightText: 2026 5thlayer
// SPDX-License-Identifier: MIT

package io.github._5thlayer.groundworks.client;

import java.util.Optional;

import com.mojang.blaze3d.platform.InputConstants;
import io.github._5thlayer.groundworks.StretchPayload;
import io.github._5thlayer.groundworks.Stretches;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.client.settings.KeyModifier;
import org.jspecify.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

/**
 * The Stretch's key ({@code N}), in the game only. A press only tells the server where it aims; the
 * stretch being drawn comes back on the synced stack, and the preview redraws from it.
 */
final class StretchKeys {

    private static final KeyMapping STRETCH = new KeyMapping(Stretches.KEY,
            KeyConflictContext.IN_GAME, KeyModifier.NONE, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_N, GroundworksClient.KEYS);

    /**
     * How far away, in blocks, a block still counts as aimed at, though out of reach, rather than as
     * the air. Short enough that a stretch can be cleared in a cave or a hall, with no sky to aim at.
     */
    private static final double AIMED_WITHIN = 16;

    private StretchKeys() {
    }

    static void onRegisterKeys(RegisterKeyMappingsEvent event) {
        event.register(STRETCH);
    }

    static void onClientTick(ClientTickEvent.Post event) {
        while (STRETCH.consumeClick()) {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.player != null) {
                press(minecraft.player, minecraft.hitResult);
            }
        }
    }

    /**
     * A press at a block in reach, or in the air, is the server's to decide. The game calls a block
     * out of reach a miss too, and a press there is more likely an end aimed too far than a stretch
     * given up, so it is refused here and clears nothing. Nor does a press at an entity.
     */
    private static void press(LocalPlayer player, @Nullable HitResult aim) {
        if (aim == null || aim.getType() == HitResult.Type.ENTITY
                || Stretches.builderOf(player.getMainHandItem().getItem()) == null) {
            return;
        }
        if (aim instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK) {
            ClientPacketDistributor.sendToServer(new StretchPayload(Optional.of(hit)));
        } else if (player.pick(AIMED_WITHIN, 1, false).getType() == HitResult.Type.MISS) {
            ClientPacketDistributor.sendToServer(new StretchPayload(Optional.empty()));
        } else {
            player.sendOverlayMessage(Component.translatable("message.groundworks.stretch_out_of_reach"));
        }
    }
}
