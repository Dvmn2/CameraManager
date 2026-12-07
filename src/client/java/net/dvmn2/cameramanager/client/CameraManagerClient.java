package net.dvmn2.cameramanager.client;

import net.dvmn2.cameramanager.client.effect.EffectController;
import net.dvmn2.cameramanager.client.network.EffectPayload;
import net.dvmn2.cameramanager.client.network.StopPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;

/** Client entrypoint: only registers payloads, receivers, events and commands. */
public final class CameraManagerClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        PayloadTypeRegistry.playS2C().register(EffectPayload.ID, EffectPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(StopPayload.ID, StopPayload.CODEC);

        ClientPlayNetworking.registerGlobalReceiver(EffectPayload.ID, (payload, context) ->
                context.client().execute(() -> EffectController.onEffect(payload)));
        ClientPlayNetworking.registerGlobalReceiver(StopPayload.ID, (payload, context) ->
                context.client().execute(() -> EffectController.onStop(payload)));

        ClientTickEvents.END_CLIENT_TICK.register(client -> EffectController.tick());
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> EffectController.stopAll());

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
                CameraManagerCommand.register(dispatcher));
    }
}
