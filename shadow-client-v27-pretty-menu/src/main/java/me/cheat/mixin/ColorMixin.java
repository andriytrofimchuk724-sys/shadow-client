package me.cheat.mixin;

import me.cheat.CtrlMenu;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public class ColorMixin {
    @Inject(method = "getTeamColorValue", at = @At("HEAD"), cancellable = true)
    private void shadow$color(CallbackInfoReturnable<Integer> info) {
        Entity self = (Entity) (Object) this;
        if (CtrlMenu.outlined(self)) info.setReturnValue(CtrlMenu.outlineColor(self));
    }
}
