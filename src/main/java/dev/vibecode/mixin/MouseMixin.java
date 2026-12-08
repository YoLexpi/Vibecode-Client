package dev.vibecode.mixin;

import dev.vibecode.render.ClickTracker;
import net.minecraft.client.Mouse;
import net.minecraft.client.input.MouseInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Mouse.class)
public class MouseMixin {

    @Inject(method = "onMouseButton", at = @At("HEAD"))
    private void vibecode$trackClicks(long window, MouseInput input, int action, CallbackInfo info) {
        if (action == 1) {
            ClickTracker.press(input.button());
        }
    }
}
