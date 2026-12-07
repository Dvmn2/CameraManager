package net.dvmn2.cameramanager.client.mixin;

import net.dvmn2.cameramanager.client.effect.EffectController;
import net.dvmn2.cameramanager.client.state.CameraOffsets;
import net.dvmn2.cameramanager.client.state.CameraState;
import net.minecraft.client.render.Camera;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.joml.Quaternionf;
import org.joml.Quaternionfc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Moves the camera after the vanilla update by the offsets sampled by {@link EffectController}. There is no
 * Fabric API event for the camera, hence the mixin. The shadowed members depend on the Yarn names of
 * Minecraft 1.21.11; a mismatch fails the injection at launch (defaultRequire = 1).
 *
 * <p>Roll is applied to the camera rotation quaternion, which is read through {@code Camera.getRotation()}
 * and not shadowed, so a changed name fails at compile time.
 */
@Mixin(Camera.class)
public abstract class CameraMixin {

    /**
     * Converts positive roll to a horizon tilt to the right. Flip the sign if the roll direction is inverted in
     * game.
     */
    private static final float ROLL_SIGN = -1f;

    @Shadow
    public abstract float getYaw();

    @Shadow
    public abstract float getPitch();

    @Shadow
    protected abstract void setRotation(float yaw, float pitch);

    @Shadow
    public abstract Vec3d getCameraPos();

    @Shadow
    protected abstract void setPos(double x, double y, double z);

    @Inject(
            method = "update(Lnet/minecraft/world/World;Lnet/minecraft/entity/Entity;ZZF)V",
            at = @At("TAIL")
    )
    private void cameramanager$applyEffects(World area, Entity focusedEntity, boolean thirdPerson,
                                            boolean inverseView, float tickDelta, CallbackInfo ci) {
        try {
            if (!EffectController.sample(tickDelta)) {
                return;
            }
            CameraOffsets offsets = CameraState.offsets();
            float yaw = this.getYaw() + offsets.yaw();
            float pitch = this.getPitch() + offsets.pitch();
            this.setRotation(yaw, pitch);

            if (offsets.roll() != 0f) {
                Quaternionfc rotation = ((Camera) (Object) this).getRotation();
                if (rotation instanceof Quaternionf mutable) {
                    mutable.rotateZ((float) Math.toRadians(offsets.roll()) * ROLL_SIGN);
                }
            }

            offsets.resolve(yaw, pitch);
            Vec3d pos = this.getCameraPos();
            this.setPos(pos.x + offsets.deltaX(), pos.y + offsets.deltaY(), pos.z + offsets.deltaZ());
        } catch (RuntimeException | LinkageError ex) {
            EffectController.disableAfterFailure(ex);
        }
    }
}
