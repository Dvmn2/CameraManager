package net.dvmn2.cameramanager.client;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.dvmn2.cameramanager.client.effect.EffectController;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.text.Text;

/**
 * Client-side commands that let the player control camera effects regardless of the server.
 * <pre>
 * /cameraclient off
 * /cameraclient on
 * /cameraclient stop
 * /cameraclient status
 * /cameraclient intensity &lt;percent&gt;
 * /cameraclient reduce-motion &lt;enabled&gt;
 * </pre>
 * The root differs from the plugin's {@code /cameramanager}: Fabric would otherwise handle the whole
 * {@code /cameramanager} tree on the client and never send the server subcommands to the server.
 */
public final class CameraManagerCommand {

    private static final String ARG_PERCENT = "percent";
    private static final String ARG_ENABLED = "enabled";
    private static final int PERCENT_MAX = 100;
    private static final float PERCENT_DIVISOR = 100f;

    private CameraManagerCommand() {
    }

    public static void register(CommandDispatcher<FabricClientCommandSource> dispatcher) {
        dispatcher.register(ClientCommandManager.literal("cameraclient")
                .then(ClientCommandManager.literal("off")
                        .executes(ctx -> setEnabled(ctx, false)))
                .then(ClientCommandManager.literal("on")
                        .executes(ctx -> setEnabled(ctx, true)))
                .then(ClientCommandManager.literal("stop")
                        .executes(CameraManagerCommand::stop))
                .then(ClientCommandManager.literal("status")
                        .executes(CameraManagerCommand::status))
                .then(ClientCommandManager.literal("intensity")
                        .then(ClientCommandManager.argument(ARG_PERCENT, IntegerArgumentType.integer(0, PERCENT_MAX))
                                .executes(CameraManagerCommand::setIntensity)))
                .then(ClientCommandManager.literal("reduce-motion")
                        .then(ClientCommandManager.argument(ARG_ENABLED, BoolArgumentType.bool())
                                .executes(CameraManagerCommand::setReduceMotion))));
    }

    private static int setEnabled(CommandContext<FabricClientCommandSource> ctx, boolean enabled) {
        CameraManagerConfig config = CameraManagerConfig.get();
        config.enabled = enabled;
        config.save();
        if (!enabled) {
            EffectController.stopAll();
        }
        ctx.getSource().sendFeedback(Text.translatable(
                enabled ? "cameramanager.enabled" : "cameramanager.disabled"));
        return Command.SINGLE_SUCCESS;
    }

    private static int stop(CommandContext<FabricClientCommandSource> ctx) {
        EffectController.stopAll();
        ctx.getSource().sendFeedback(Text.translatable("cameramanager.stopped"));
        return Command.SINGLE_SUCCESS;
    }

    private static int status(CommandContext<FabricClientCommandSource> ctx) {
        CameraManagerConfig config = CameraManagerConfig.get();
        ctx.getSource().sendFeedback(Text.translatable("cameramanager.status",
                state(config.enabled),
                Math.round(config.intensity * PERCENT_DIVISOR),
                state(config.reduceMotion)));
        return Command.SINGLE_SUCCESS;
    }

    private static int setIntensity(CommandContext<FabricClientCommandSource> ctx) {
        int percent = IntegerArgumentType.getInteger(ctx, ARG_PERCENT);
        CameraManagerConfig config = CameraManagerConfig.get();
        config.intensity = percent / PERCENT_DIVISOR;
        config.save();
        ctx.getSource().sendFeedback(Text.translatable("cameramanager.intensity_set", percent));
        return Command.SINGLE_SUCCESS;
    }

    private static int setReduceMotion(CommandContext<FabricClientCommandSource> ctx) {
        boolean enabled = BoolArgumentType.getBool(ctx, ARG_ENABLED);
        CameraManagerConfig config = CameraManagerConfig.get();
        config.reduceMotion = enabled;
        config.save();
        ctx.getSource().sendFeedback(Text.translatable("cameramanager.reduce_motion_set", state(enabled)));
        return Command.SINGLE_SUCCESS;
    }

    private static Text state(boolean value) {
        return Text.translatable(value ? "cameramanager.state_on" : "cameramanager.state_off");
    }
}
