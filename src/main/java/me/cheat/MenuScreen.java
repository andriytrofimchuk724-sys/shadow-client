package me.cheat;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.text.Text;

public class MenuScreen extends Screen {
    public MenuScreen() {
        super(Text.literal("Shadow Client"));
    }

    @Override
    protected void init() {
        add(0, "Fly", CtrlMenu.fly, () -> {
            CtrlMenu.fly = !CtrlMenu.fly;
            if (!CtrlMenu.fly) CtrlMenu.disableFly(client.player);
        });
        add(1, "Fullbright", CtrlMenu.fullbright, () -> {
            CtrlMenu.fullbright = !CtrlMenu.fullbright;
            if (!CtrlMenu.fullbright) client.player.removeStatusEffect(StatusEffects.NIGHT_VISION);
        });
        add(2, "AutoSprint", CtrlMenu.sprint, () -> CtrlMenu.sprint = !CtrlMenu.sprint);
    }

    private void add(int row, String name, boolean on, Runnable action) {
        addDrawableChild(ButtonWidget.builder(Text.literal(name + ": " + (on ? "ON" : "OFF")), b -> {
            action.run();
            clearAndInit();
        }).dimensions(width / 2 - 75, height / 2 - 36 + row * 24, 150, 20).build());
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(textRenderer, title, width / 2, height / 2 - 52, 0xFFFFFFFF);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
