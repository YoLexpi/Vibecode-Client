package dev.vibecode.mixin;

import dev.vibecode.modules.NoHurtCam;
import dev.vibecode.modules.Zoom;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GameRenderer.class)
public class GameRendererMixin {

    @Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
    private void vibecode$zoom(Camera camera, float tickProgress, boolean changingFov, CallbackInfoReturnable<Float> info) {
        Zoom zoom = Zoom.INSTANCE;
        if (zoom.isEnabled()) {
            info.setReturnValue(info.getReturnValue() * zoom.fovMultiplier(0.05f));
        }
    }

    @Inject(method = "tiltViewWhenHurt", at = @At("HEAD"), cancellable = true)
    private void vibecode$noHurtCam(MatrixStack matrices, float tickProgress, CallbackInfo info) {
        if (NoHurtCam.INSTANCE.isEnabled()) {
            info.cancel();
        }
    }
}
