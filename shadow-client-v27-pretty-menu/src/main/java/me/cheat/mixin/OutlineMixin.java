package me.cheat.mixin;

import me.cheat.CtrlMenu;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MinecraftClient.class)
public class OutlineMixin {
    @Inject(method = "hasOutline", at = @At("HEAD"), cancellable = true)
    private void shadow$outline(Entity entity, CallbackInfoReturnable<Boolean> info) {
        if (CtrlMenu.outlined(entity)) info.setReturnValue(true);
    }

    @Inject(method = "handleBlockBreaking", at = @At("HEAD"), cancellable = true)
    private void shadow$keepMining(boolean breaking, CallbackInfo info) {
        if (CtrlMenu.mining) info.cancel();
    }
}
