package me.cheat;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.DeathScreen;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.util.InputUtil;
import net.minecraft.command.argument.EntityAnchorArgumentType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Items;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.util.Hand;
import org.lwjgl.glfw.GLFW;

import java.util.HashSet;
import java.util.Set;

public class CtrlMenu implements ClientModInitializer {
    public static final Set<String> enabled = new HashSet<>();
    private int ticks;
    private boolean wasDown;

    @Override
    public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
    }

    private void tick(MinecraftClient client) {
        boolean down = InputUtil.isKeyPressed(client.getWindow(), GLFW.GLFW_KEY_LEFT_CONTROL);
        ClientPlayerEntity player = client.player;
        if (player != null) {
            if (down && !wasDown && client.currentScreen == null) {
                client.setScreen(new MenuScreen());
            }
            combat(client, player);
            if (enabled.contains("Fly")) player.getAbilities().allowFlying = true;
            if (enabled.contains("Fullbright")) {
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION, 400, 0, false, false, false));
            }
            boolean moving = player.input.hasForwardMovement() && !player.horizontalCollision;
            if (enabled.contains("AutoSprint") && moving) player.setSprinting(true);
            if (enabled.contains("BunnyHop") && moving && player.isOnGround()) player.jump();
            if (enabled.contains("NoWeather")) client.world.setRainGradient(0);
            if (enabled.contains("AutoRespawn") && client.currentScreen instanceof DeathScreen) {
                player.requestRespawn();
                client.setScreen(null);
            }
            if (enabled.contains("AntiAFK") && ++ticks % 200 == 0) player.swingHand(Hand.MAIN_HAND);
        }
        wasDown = down;
    }

    private void combat(MinecraftClient client, ClientPlayerEntity player) {
        if (client.currentScreen != null) return;

        if (enabled.contains("AutoTotem") && !player.getOffHandStack().isOf(Items.TOTEM_OF_UNDYING)) {
            for (int i = 0; i < 36; i++) {
                if (player.getInventory().getStack(i).isOf(Items.TOTEM_OF_UNDYING)) {
                    int slot = i < 9 ? i + 36 : i;
                    client.interactionManager.clickSlot(player.playerScreenHandler.syncId, slot, 40, SlotActionType.SWAP, player);
                    break;
                }
            }
        }

        boolean aim = enabled.contains("AimBot");
        boolean aura = enabled.contains("KillAura");
        if (!aim && !aura) return;

        PlayerEntity target = null;
        double best = aim ? 36 : 9;
        for (PlayerEntity other : client.world.getPlayers()) {
            double distance = player.squaredDistanceTo(other);
            if (other != player && other.isAlive() && !other.isSpectator() && !other.isCreative()
                    && distance < best && player.canSee(other)) {
                target = other;
                best = distance;
            }
        }
        if (target == null) return;

        if (aim) player.lookAt(EntityAnchorArgumentType.EntityAnchor.EYES, target.getEyePos());
        if (aura && best < 9 && player.getAttackCooldownProgress(0) >= 1) {
            client.interactionManager.attackEntity(player, target);
            player.swingHand(Hand.MAIN_HAND);
        }
    }

    public static void disableFly(ClientPlayerEntity player) {
        if (!player.isCreative() && !player.isSpectator()) {
            player.getAbilities().allowFlying = false;
            player.getAbilities().flying = false;
        }
    }
}
