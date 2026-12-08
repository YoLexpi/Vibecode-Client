package dev.vibecode.render;

import dev.vibecode.modules.Zoom;
import dev.vibecode.ui.hud.HudData;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.network.ServerInfo;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectCategory;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.hit.EntityHitResult;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/** Supplies live game values to the HUD. */
public final class GameHudData implements HudData {

    @Override
    public int fps() {
        return MinecraftClient.getInstance().getCurrentFps();
    }

    @Override
    public int ping() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.getNetworkHandler() == null) {
            return 0;
        }
        PlayerListEntry entry = client.getNetworkHandler().getPlayerListEntry(client.player.getUuid());
        return entry == null ? 0 : entry.getLatency();
    }

    @Override
    public double x() {
        ClientPlayerEntity player = MinecraftClient.getInstance().player;
        return player == null ? 0 : player.getX();
    }

    @Override
    public double y() {
        ClientPlayerEntity player = MinecraftClient.getInstance().player;
        return player == null ? 0 : player.getY();
    }

    @Override
    public double z() {
        ClientPlayerEntity player = MinecraftClient.getInstance().player;
        return player == null ? 0 : player.getZ();
    }

    @Override
    public int cpsLeft() {
        return ClickTracker.cps(0);
    }

    @Override
    public int cpsRight() {
        return ClickTracker.cps(1);
    }

    @Override
    public double speed() {
        ClientPlayerEntity player = MinecraftClient.getInstance().player;
        if (player == null) {
            return 0;
        }
        var velocity = player.getVelocity();
        return Math.sqrt(velocity.x * velocity.x + velocity.z * velocity.z) * 20.0;
    }

    @Override
    public long worldTime() {
        MinecraftClient client = MinecraftClient.getInstance();
        return client.world == null ? 0L : client.world.getTimeOfDay();
    }

    @Override
    public float yaw() {
        ClientPlayerEntity player = MinecraftClient.getInstance().player;
        return player == null ? 0f : player.getYaw();
    }

    @Override
    public boolean keyDown(int glfwKey) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.getWindow() == null) {
            return false;
        }
        return InputUtil.isKeyPressed(client.getWindow(), glfwKey);
    }

    @Override
    public boolean mouseDown(int button) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.getWindow() == null) {
            return false;
        }
        return GLFW.glfwGetMouseButton(client.getWindow().getHandle(), button) == GLFW.GLFW_PRESS;
    }

    @Override
    public float zoomFactor() {
        return Zoom.INSTANCE.activeFactor();
    }

    @Override
    public List<Object> gear() {
        List<Object> items = new ArrayList<>(5);
        ClientPlayerEntity player = MinecraftClient.getInstance().player;
        if (player == null) {
            return items;
        }
        addIfPresent(items, player.getEquippedStack(EquipmentSlot.HEAD));
        addIfPresent(items, player.getEquippedStack(EquipmentSlot.CHEST));
        addIfPresent(items, player.getEquippedStack(EquipmentSlot.LEGS));
        addIfPresent(items, player.getEquippedStack(EquipmentSlot.FEET));
        addIfPresent(items, player.getMainHandStack());
        return items;
    }

    private static void addIfPresent(List<Object> items, ItemStack stack) {
        if (stack != null && !stack.isEmpty()) {
            items.add(stack);
        }
    }

    @Override
    public float durability(Object stack) {
        if (!(stack instanceof ItemStack item) || item.isEmpty() || !item.isDamageable()) {
            return -1f;
        }
        int max = item.getMaxDamage();
        if (max <= 0) {
            return -1f;
        }
        return Math.max(0f, 1f - (float) item.getDamage() / max);
    }

    @Override
    public List<HudData.Effect> effects() {
        ClientPlayerEntity player = MinecraftClient.getInstance().player;
        if (player == null) {
            return List.of();
        }
        List<HudData.Effect> effects = new ArrayList<>();
        for (StatusEffectInstance instance : player.getStatusEffects()) {
            StatusEffect effect = instance.getEffectType().value();
            StatusEffectCategory category = effect.getCategory();
            HudData.Effect.Kind kind = category == StatusEffectCategory.BENEFICIAL
                    ? HudData.Effect.Kind.BENEFICIAL
                    : category == StatusEffectCategory.HARMFUL
                            ? HudData.Effect.Kind.HARMFUL
                            : HudData.Effect.Kind.NEUTRAL;
            int ticks = instance.getDuration();
            effects.add(new HudData.Effect(effect.getName().getString(), instance.getAmplifier(),
                    ticks <= 0 ? -1 : ticks / 20, kind));
        }
        return effects;
    }

    @Override
    public HudData.Target target() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null) {
            return null;
        }
        Entity entity = null;
        if (client.crosshairTarget instanceof EntityHitResult hit) {
            entity = hit.getEntity();
        } else if (client.targetedEntity != null) {
            entity = client.targetedEntity;
        }
        if (!(entity instanceof LivingEntity living) || living == client.player) {
            return null;
        }
        return new HudData.Target(living.getName().getString(), living.getHealth(),
                Math.max(1f, living.getMaxHealth()), living.getAbsorptionAmount(),
                client.player.distanceTo(living), living instanceof PlayerEntity);
    }

    @Override
    public HudData.Server server() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.isInSingleplayer()) {
            return new HudData.Server("Singleplayer", 1);
        }
        ServerInfo entry = client.getCurrentServerEntry();
        String address = entry == null || entry.address == null || entry.address.isBlank()
                ? "Multiplayer" : entry.address;
        int players = client.getNetworkHandler() == null ? 0 : client.getNetworkHandler().getPlayerList().size();
        return new HudData.Server(address, players);
    }

    @Override
    public boolean hasPlayer() {
        MinecraftClient client = MinecraftClient.getInstance();
        return client.player != null && client.world != null;
    }
}
