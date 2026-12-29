package me.cheat;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.text.Text;

public class MenuScreen extends Screen {
    private static final String[] TITLES = {"Combat", "Movement", "Render", "Player", "Utilities"};
    private static final String[][] MODULES = {
        {"KillAura", "AimBot", "AutoTotem"},
        {"Fly", "AutoSprint", "BunnyHop"},
        {"Fullbright", "NoWeather"},
        {"AutoRespawn"},
        {"AntiAFK"}
    };
    private static final int W = 76, GAP = 4, ROW = 18, TOP = 40, HEIGHT = 92;

    public MenuScreen() {
        super(Text.literal("Shadow Client"));
    }

    private int panelX(int column) {
        return width / 2 - (TITLES.length * (W + GAP) - GAP) / 2 + column * (W + GAP);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        context.drawCenteredTextWithShadow(textRenderer, title, width / 2, TOP - 16, 0xFFFFFFFF);
        for (int c = 0; c < TITLES.length; c++) {
            int x = panelX(c);
            context.fill(x, TOP, x + W, TOP + HEIGHT, 0xE6101218);
            context.drawTextWithShadow(textRenderer, TITLES[c], x + 6, TOP + 6, 0xFFFFFFFF);
            for (int r = 0; r < MODULES[c].length; r++) {
                String name = MODULES[c][r];
                boolean on = CtrlMenu.enabled.contains(name);
                int y = TOP + 22 + r * ROW;
                context.fill(x + 3, y, x + W - 3, y + ROW - 2, on ? 0xFF2A2F3D : 0xFF181B23);
                context.drawTextWithShadow(textRenderer, name, x + 6, y + 4, on ? 0xFFFFFFFF : 0xFF8A8F99);
                if (on) context.fill(x + W - 8, y + 6, x + W - 5, y + 9, 0xFF7C9CFF);
            }
        }
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        for (int c = 0; c < TITLES.length; c++) {
            for (int r = 0; r < MODULES[c].length; r++) {
                int x = panelX(c) + 3, y = TOP + 22 + r * ROW;
                if (click.x() >= x && click.x() < x + W - 6 && click.y() >= y && click.y() < y + ROW - 2) {
                    toggle(MODULES[c][r]);
                    return true;
                }
            }
        }
        return super.mouseClicked(click, doubled);
    }

    private void toggle(String name) {
        if (CtrlMenu.enabled.remove(name)) {
            if (name.equals("Fly")) CtrlMenu.disableFly(client.player);
            if (name.equals("Fullbright")) client.player.removeStatusEffect(StatusEffects.NIGHT_VISION);
        } else {
            CtrlMenu.enabled.add(name);
        }
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
