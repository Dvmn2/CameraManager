package net.dvmn2.cameramanager.client.mixin;

import net.dvmn2.cameramanager.client.shake.ShakeController;
import net.dvmn2.cameramanager.client.state.ShakeState;
import net.minecraft.client.render.Camera;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.joml.Vector3fc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Shifts the camera after the vanilla update by the offsets sampled by {@link ShakeController}. There is no
 * Fabric API event for the camera, hence the mixin. The shadowed members depend on the Yarn names of
 * Minecraft 1.21.11; a mismatch fails the injection at launch (defaultRequire = 1).
 */
@Mixin(Camera.class)
public abstract class CameraMixin {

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

    @Shadow
    public abstract Vector3fc getHorizontalPlane();

    @Shadow
    public abstract Vector3fc getVerticalPlane();

    @Inject(
            method = "update(Lnet/minecraft/world/World;Lnet/minecraft/entity/Entity;ZZF)V",
            at = @At("TAIL")
    )
    private void cameramanager$applyShake(World area, Entity focusedEntity, boolean thirdPerson,
                                          boolean inverseView, float tickDelta, CallbackInfo ci) {
        try {
            if (!ShakeController.sample()) {
                return;
            }
            this.setRotation(this.getYaw() + ShakeState.yawOffset(), this.getPitch() + ShakeState.pitchOffset());

            Vector3fc right = this.getHorizontalPlane();
            Vector3fc up = this.getVerticalPlane();
            float rightOffset = ShakeState.rightOffset();
            float upOffset = ShakeState.upOffset();
            Vec3d pos = this.getCameraPos();
            this.setPos(
                    pos.x + right.x() * rightOffset + up.x() * upOffset,
                    pos.y + right.y() * rightOffset + up.y() * upOffset,
                    pos.z + right.z() * rightOffset + up.z() * upOffset);
        } catch (RuntimeException | LinkageError ex) {
            ShakeController.disableAfterFailure(ex);
        }
    }
}
