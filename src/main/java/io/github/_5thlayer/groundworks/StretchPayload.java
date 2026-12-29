// SPDX-FileCopyrightText: 2026 5thlayer
// SPDX-License-Identifier: MIT

package io.github._5thlayer.groundworks;

import java.util.Optional;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * The Stretch's key was pressed, with the hit under the crosshair, or none in the air. The client
 * only says where; the server decides whether it starts, anchors or clears.
 */
public record StretchPayload(Optional<BlockHitResult> aimed) implements CustomPacketPayload {

    public static final Type<StretchPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(Groundworks.MOD_ID, "stretch"));

    static final StreamCodec<FriendlyByteBuf, StretchPayload> STREAM_CODEC =
            RotatePayload.HIT_CODEC.apply(ByteBufCodecs::optional).map(StretchPayload::new, StretchPayload::aimed);

    /** Bumped when a payload's shape changes, so a client on the old shape is refused rather than misread. */
    private static final String VERSION = "1";

    @Override
    public Type<StretchPayload> type() {
        return TYPE;
    }

    static void register(RegisterPayloadHandlersEvent event) {
        event.registrar(VERSION).playToServer(TYPE, STREAM_CODEC, StretchPayload::handle);
    }

    /**
     * A hit out of reach is dropped rather than taken for the air, which would clear the stretch. It
     * is checked before anything reads the block, since a modified client may aim anywhere and
     * reading an unloaded block would load its chunk.
     */
    private static void handle(StretchPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player && !player.isSpectator()
                && payload.aimed().map(hit -> Rotate.reaches(player, hit)).orElse(true)) {
            Stretches.press(player, payload.aimed().orElse(null));
        }
    }
}
