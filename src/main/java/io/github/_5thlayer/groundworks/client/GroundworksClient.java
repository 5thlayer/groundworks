// SPDX-FileCopyrightText: 2026 5thlayer
// SPDX-License-Identifier: MIT

package io.github._5thlayer.groundworks.client;

import io.github._5thlayer.groundworks.Assemblies;
import io.github._5thlayer.groundworks.Blueprints;
import io.github._5thlayer.groundworks.Groundworks;

import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * The client half: the Placement Preview, which has no toggle and no state beyond its own cache,
 * the Dismantle's preview, which takes the frame before any Consumer's Takeover, the Stretch's
 * markers, a blank sheet's Corner and Selection and a sheet's tooltip, and the keys for Rotate,
 * for Raise and Lower, for Next Choice, for Undo Paste, and for the Stretch Toggle, which the client config remembers.
 */
@Mod(value = Groundworks.MOD_ID, dist = Dist.CLIENT)
public final class GroundworksClient {

    /** Groundworks' key category, which Rotate's keys and Raise's share. */
    static final KeyMapping.Category KEYS =
            new KeyMapping.Category(Identifier.fromNamespaceAndPath(Groundworks.MOD_ID, Groundworks.MOD_ID));

    public GroundworksClient(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.CLIENT, GroundworksClientConfig.SPEC);
        modBus.addListener(RegisterKeyMappingsEvent.class, event -> event.registerCategory(KEYS));
        NeoForge.EVENT_BUS.addListener(PlacementPreview::onSubmitGeometry);
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, DismantlePreview::onTakeover);
        NeoForge.EVENT_BUS.addListener(StretchPreview::onMarker);
        NeoForge.EVENT_BUS.addListener(BlueprintPreview::onMarker);
        NeoForge.EVENT_BUS.addListener(SheetTooltip::onTooltip);
        modBus.addListener(RotateKeys::onRegisterKeys);
        NeoForge.EVENT_BUS.addListener(RotateKeys::onClientTick);
        modBus.addListener(RaiseKeys::onRegisterKeys);
        NeoForge.EVENT_BUS.addListener(RaiseKeys::onClientTick);
        modBus.addListener(NextChoiceKeys::onRegisterKeys);
        NeoForge.EVENT_BUS.addListener(NextChoiceKeys::onClientTick);
        modBus.addListener(UndoPasteKeys::onRegisterKeys);
        NeoForge.EVENT_BUS.addListener(UndoPasteKeys::onClientTick);
        modBus.addListener(StretchToggleKeys::onRegisterKeys);
        NeoForge.EVENT_BUS.addListener(StretchToggleKeys::onClientTick);
        NeoForge.EVENT_BUS.addListener(StretchToggleKeys::onLoggingIn);
        // A server's Assemblies are its own, so a later server without them draws none.
        NeoForge.EVENT_BUS.addListener(ClientPlayerNetworkEvent.LoggingOut.class, event -> Assemblies.forget());
        // So are its Blueprints.
        NeoForge.EVENT_BUS.addListener(ClientPlayerNetworkEvent.LoggingOut.class, event -> Blueprints.forget());
    }
}
