package dev.vibecode.modules;

import dev.vibecode.core.BoolSetting;
import dev.vibecode.core.Category;
import dev.vibecode.core.Icons;
import dev.vibecode.core.Module;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.network.packet.c2s.play.UpdateSelectedSlotC2SPacket;
import net.minecraft.util.hit.BlockHitResult;

import java.util.List;

/**
 * While the attack key is held on a block, switches the hotbar to whichever
 * stack mines that block fastest. The slot packet keeps the server in sync.
 */
public final class AutoTool extends Module {
    private final BoolSetting sneakOnly = add(new BoolSetting("sneak", "Only while sneaking", false));
    private int cooldown;

    public AutoTool() {
        super("autotool", "Auto Tool", "Switches to the best tool", Category.MISC, Icons.SWORD);
        onEnableAction(() -> cooldown = 0);
    }

    @Override
    public void onTick() {
        MinecraftClient client = MinecraftClient.getInstance();
        ClientPlayerEntity player = client.player;
        if (player == null || client.world == null || cooldown-- > 0) {
            return;
        }
        if (!client.options.attackKey.isPressed()) {
            return;
        }
        if (sneakOnly.get() && !player.isSneaking()) {
            return;
        }
        if (!(client.crosshairTarget instanceof BlockHitResult hit)) {
            return;
        }
        List<ItemStack> stacks = player.getInventory().getMainStacks();
        int best = -1;
        float bestSpeed = 1.0f;
        int hotbar = Math.min(9, stacks.size());
        for (int i = 0; i < hotbar; i++) {
            ItemStack stack = stacks.get(i);
            if (stack.isEmpty()) {
                continue;
            }
            float speed = stack.getMiningSpeedMultiplier(client.world.getBlockState(hit.getBlockPos()));
            if (speed > bestSpeed + 0.01f) {
                bestSpeed = speed;
                best = i;
            }
        }
        if (best >= 0 && best != player.getInventory().getSelectedSlot()) {
            player.getInventory().setSelectedSlot(best);
            if (client.getNetworkHandler() != null) {
                client.getNetworkHandler().sendPacket(new UpdateSelectedSlotC2SPacket(best));
            }
            cooldown = 2;
        }
    }
}
