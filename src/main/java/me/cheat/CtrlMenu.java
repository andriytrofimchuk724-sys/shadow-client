package me.cheat;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import org.lwjgl.glfw.GLFW;

public class CtrlMenu implements ClientModInitializer {
    public static boolean fly, fullbright, sprint;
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
            if (fly) player.getAbilities().allowFlying = true;
            if (fullbright) {
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION, 400, 0, false, false, false));
            }
            if (sprint && player.input.hasForwardMovement() && !player.horizontalCollision) {
                player.setSprinting(true);
            }
        }
        wasDown = down;
    }

    public static void disableFly(ClientPlayerEntity player) {
        if (!player.isCreative() && !player.isSpectator()) {
            player.getAbilities().allowFlying = false;
            player.getAbilities().flying = false;
        }
    }
}
