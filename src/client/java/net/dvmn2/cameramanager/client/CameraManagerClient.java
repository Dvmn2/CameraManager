package net.dvmn2.cameramanager.client;

import net.dvmn2.cameramanager.client.network.ShakePayload;
import net.dvmn2.cameramanager.client.network.ShakeStopPayload;
import net.dvmn2.cameramanager.client.shake.ShakeController;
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
        PayloadTypeRegistry.playS2C().register(ShakePayload.ID, ShakePayload.CODEC);
        PayloadTypeRegistry.playS2C().register(ShakeStopPayload.ID, ShakeStopPayload.CODEC);

        ClientPlayNetworking.registerGlobalReceiver(ShakePayload.ID, (payload, context) ->
                context.client().execute(() -> ShakeController.onShake(payload)));
        ClientPlayNetworking.registerGlobalReceiver(ShakeStopPayload.ID, (payload, context) ->
                context.client().execute(() -> ShakeController.onStop(payload)));

        ClientTickEvents.END_CLIENT_TICK.register(client -> ShakeController.tick());
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> ShakeController.stopAll());

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
                CameraManagerCommand.register(dispatcher));
    }
}
