package dev.vibecode.gui;

import dev.vibecode.Vibecode;
import dev.vibecode.render.McCanvas;
import dev.vibecode.ui.ClickGui;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;

/** Host screen for the click GUI. */
public final class VibecodeScreen extends Screen {
    private final ClickGui gui = Vibecode.gui();
    private long lastFrame = System.nanoTime();

    public VibecodeScreen() {
        super(Text.literal("Vibecode"));
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        long now = System.nanoTime();
        float dt = Math.min(0.1f, (now - lastFrame) / 1_000_000_000f);
        lastFrame = now;
        gui.render(new McCanvas(context), this.width, this.height, mouseX, mouseY, dt);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        return gui.mouseClicked(click.x(), click.y(), click.button());
    }

    @Override
    public boolean mouseReleased(Click click) {
        gui.mouseReleased();
        return super.mouseReleased(click);
    }

    @Override
    public boolean mouseDragged(Click click, double offsetX, double offsetY) {
        gui.mouseDragged(click.x(), click.y());
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        gui.mouseScrolled(verticalAmount);
        return true;
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        if (gui.handleKey(input.key())) {
            return true;
        }
        if (input.key() == 259) { // backspace
            return gui.backspace();
        }
        return super.keyPressed(input);
    }

    @Override
    public boolean charTyped(CharInput input) {
        String typed = input.asString();
        if (!typed.isEmpty() && gui.charTyped(typed.charAt(0))) {
            return true;
        }
        return super.charTyped(input);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public void close() {
        gui.close();
        super.close();
    }
}
