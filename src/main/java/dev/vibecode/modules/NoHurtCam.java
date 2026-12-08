package dev.vibecode.modules;

import dev.vibecode.core.Category;
import dev.vibecode.core.Icons;
import dev.vibecode.core.Module;

/** Stops the camera shake when you take damage. */
public final class NoHurtCam extends Module {
    public static final NoHurtCam INSTANCE = new NoHurtCam();

    private NoHurtCam() {
        super("nohurtcam", "No Hurt Cam", "No damage shake", Category.VISUAL, Icons.HEART);
    }
}
