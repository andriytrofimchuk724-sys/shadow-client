package me.cheat;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

public class MenuScreen extends Screen {
    private static final String[] CATEGORIES = {"Combat", "Movement", "Render", "Player", "Utility"};
    private static final int W = 88, GAP = 4, ROW = 16, TOP = 28;
    private Module binding;

    public MenuScreen() {
        super(Text.literal("Shadow Client"));
    }

    private int panelX(int column) {
        return width / 2 - (CATEGORIES.length * (W + GAP) - GAP) / 2 + column * (W + GAP);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, width, height, 0x90000000);
        context.drawCenteredTextWithShadow(textRenderer, "Shadow Client", width / 2, 8, 0xFFC4B5FD);
        for (int c = 0; c < CATEGORIES.length; c++) {
            int x = panelX(c);
            context.fillGradient(x, TOP, x + W, TOP + 18, 0xFF8B5CF6, 0xFF4C1D95);
            context.drawCenteredTextWithShadow(textRenderer, CATEGORIES[c], x + W / 2, TOP + 5, 0xFFFFFFFF);
            int y = TOP + 18;
            for (Module m : Module.ALL) {
                if (!m.category.equals(CATEGORIES[c])) continue;
                boolean hover = mouseX >= x && mouseX < x + W && mouseY >= y && mouseY < y + ROW;
                context.fill(x, y, x + W, y + ROW, m.on ? 0xF03B2D6B : hover ? 0xF0252935 : 0xF012141B);
                if (m.on) context.fill(x, y, x + 2, y + ROW, 0xFFC4B5FD);
                String label = binding == m ? "Press key..." : m.name;
                context.drawTextWithShadow(textRenderer, label, x + 5, y + 4, m.on ? 0xFFFFFFFF : 0xFF9CA3AF);
                if (m.key >= 0 && hover) {
                    String key = InputUtil.Type.KEYSYM.createFromCode(m.key).getLocalizedText().getString();
                    context.drawTextWithShadow(textRenderer, "[" + key + "]", x + 2, height - 26, 0xFFC4B5FD);
                }
                y += ROW;
                if (!m.expanded) continue;
                for (Module.Setting s : m.settings) {
                    context.fill(x, y, x + W, y + ROW, 0xF01C1F2A);
                    String value = s.value == (int) s.value ? String.valueOf((int) s.value) : String.valueOf(s.value);
                    context.drawTextWithShadow(textRenderer, s.name + ": " + value, x + 9, y + 4, 0xFFD1D5DB);
                    y += ROW;
                }
            }
        }
        context.drawCenteredTextWithShadow(textRenderer, "LMB: on/off  RMB: settings  Wheel click: bind", width / 2, height - 14, 0xFF9CA3AF);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        for (int c = 0; c < CATEGORIES.length; c++) {
            int x = panelX(c);
            if (click.x() < x || click.x() >= x + W) continue;
            int y = TOP + 18;
            for (Module m : Module.ALL) {
                if (!m.category.equals(CATEGORIES[c])) continue;
                if (click.y() >= y && click.y() < y + ROW) {
                    if (click.button() == 0) CtrlMenu.toggle(m);
                    else if (click.button() == 1) m.expanded = !m.expanded;
                    else binding = m;
                    return true;
                }
                y += ROW;
                if (!m.expanded) continue;
                for (Module.Setting s : m.settings) {
                    if (click.y() >= y && click.y() < y + ROW) {
                        s.change(click.button() == 1 ? -1 : 1);
                        return true;
                    }
                    y += ROW;
                }
            }
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        if (binding == null) return super.keyPressed(input);
        int key = input.key();
        binding.key = key == GLFW.GLFW_KEY_ESCAPE || key == GLFW.GLFW_KEY_DELETE ? -1 : key;
        binding.keyWasDown = true;
        binding = null;
        return true;
    }

    @Override
    public void removed() {
        CtrlMenu.save();
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
