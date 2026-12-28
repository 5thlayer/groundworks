// SPDX-FileCopyrightText: 2026 5thlayer
// SPDX-License-Identifier: MIT

package io.github._5thlayer.groundworks;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Whether the player has the Stretch on, sent on joining and on each press of Toggle Stretch. It
 * carries the state and not a flip, so the two sides can't drift apart.
 */
public record StretchTogglePayload(boolean on) implements CustomPacketPayload {

    public static final Type<StretchTogglePayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(Groundworks.MOD_ID, "stretch_toggle"));

    static final StreamCodec<ByteBuf, StretchTogglePayload> STREAM_CODEC =
            ByteBufCodecs.BOOL.map(StretchTogglePayload::new, StretchTogglePayload::on);

    /** Bumped when a payload's shape changes, so a client on the old shape is refused rather than misread. */
    private static final String VERSION = "1";

    @Override
    public Type<StretchTogglePayload> type() {
        return TYPE;
    }

    static void register(RegisterPayloadHandlersEvent event) {
        event.registrar(VERSION).playToServer(TYPE, STREAM_CODEC, StretchTogglePayload::handle);
    }

    private static void handle(StretchTogglePayload payload, IPayloadContext context) {
        StretchToggle.set(context.player(), payload.on());
    }
}
