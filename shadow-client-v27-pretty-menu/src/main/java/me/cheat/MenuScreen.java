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
    private static final int W = 108, GAP = 8, ROW = 18, SET = 23;
    private String help = "";
    private static final String[] TITLES = {"Combat", "Movement", "Visuals", "Player", "Miscellaneous"};
    private Module binding;
    private Module.Setting dragging, typing;
    private int dragX, scroll;
    private String typed = "", search = "", status = "CFG: LMB load, RMB save";
    private boolean moving;

    public MenuScreen() {
        super(Text.literal("Shadow Client"));
    }

    private int panelX(int column) {
        return width / 2 - (CATEGORIES.length * (W + GAP) - GAP) / 2 + column * (W + GAP);
    }

    private int top() {
        return Math.max(14, (height - 60 - panelHeight()) / 2 + 14);
    }

    private int panelHeight() {
        return Math.min(height - 68, 258);
    }

    private int bottom() {
        return top() + panelHeight();
    }

    private static String number(float v) {
        return v == (int) v ? String.valueOf((int) v) : String.valueOf(v);
    }

    private boolean shown(Module m, String category) {
        return m.category.equals(category) && m.name.toLowerCase().contains(search);
    }

    private static void box(DrawContext context, int x1, int y1, int x2, int y2, int color) {
        Smooth.rect(context, x1, y1, x2, y2, y2 - y1 > 40 ? 8 : 4, color);
    }

    private void write(DrawContext context, String value, int x, int y, int color) {
        context.drawText(textRenderer, Smooth.text(value), x, y, color, false);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, width, height, 0x40000000);
        help = "";
        if (dragging != null) {
            float part = Math.max(0, Math.min(1, (mouseX - dragX) / (float) (W - 14)));
            float raw = part * (dragging.max - dragging.min);
            dragging.value = dragging.min + Math.round(raw / dragging.step) * dragging.step;
        }
        for (int c = 0; c < CATEGORIES.length; c++) {
            int x = panelX(c);
            int TOP = top();
            box(context, x, TOP, x + W, bottom(), 0xD811131A);
            context.drawCenteredTextWithShadow(textRenderer, Smooth.text(TITLES[c]), x + W / 2, TOP + 7, 0xFFF2F6FF);
            context.fill(x + 7, TOP + 22, x + W - 7, TOP + 24, 0xFF27364F);
            context.fill(x + 7, TOP + 22, x + W - 7, TOP + 24, 0xFF5B93F0);
            context.enableScissor(x, TOP + 20, x + W, bottom() - 3);
            int y = TOP + 22 - scroll;
            for (Module m : Module.ALL) {
                if (!shown(m, CATEGORIES[c])) continue;
                boolean hover = mouseX >= x && mouseX < x + W && mouseY >= y && mouseY < y + ROW;
                if (m.on || hover) box(context, x + 3, y, x + W - 3, y + ROW - 1, m.on ? 0xC02F568F : 0x503B465A);
                if (m.on) context.fill(x + 4, y + 3, x + 6, y + ROW - 4, 0xFF72A9FF);
                context.fill(x + 9, y + ROW - 1, x + W - 9, y + ROW, 0x20FFFFFF);
                context.drawTextWithShadow(textRenderer, Smooth.text(m.name), x + 10, y + 4, m.on ? 0xFFF5F8FF : 0xFFB4BDCC);
                box(context, x + W - 22, y + 5, x + W - 10, y + 13, m.on ? 0xFF75A9FF : 0xFF394252);
                context.drawTextWithShadow(textRenderer, Smooth.text("..."), x + W - 9, y + 3, 0xFFCBD5E1);
                y += ROW;
                if (!m.expanded) continue;
                for (Module.Setting s : m.settings) {
                    boolean over = mouseX >= x && mouseX < x + W && mouseY >= y && mouseY < y + SET;
                    if (over) help = Labels.help(s.name);
                    box(context, x + 3, y, x + W - 3, y + SET - 1, over ? 0xF03A4964 : 0xF0262D3B);
                    String value = s.options != null ? s.options[(int) s.value] : typing == s ? typed + "_" : number(s.value);
                    write(context, Labels.name(s.name), x + 7, y + 3, 0xFFB6BCC8);
                    int right = x + W - 7 - textRenderer.getWidth(Smooth.text(value));
                    if (s.options != null && textRenderer.getWidth(Smooth.text(Labels.name(s.name) + value)) > W - 18) {
                        write(context, value, x + 7, y + 11, 0xFF8DBBFF);
                    } else {
                        write(context, value, right, y + 3, 0xFF8DBBFF);
                    }
                    if (s.options == null) {
                        int end = x + 7 + (int) ((W - 14) * (s.value - s.min) / (s.max - s.min));
                        context.fill(x + 7, y + 14, x + W - 7, y + 16, 0xFF454C5E);
                        context.fill(x + 7, y + 14, end, y + 16, 0xFF5B93F0);
                        box(context, end - 2, y + 13, end + 2, y + 17, 0xFFFFFFFF);
                    }
                    y += SET;
                    if (s.options == null || !s.open) continue;
                    for (int i = 0; i < s.options.length; i++) {
                        box(context, x + 10, y, x + W - 6, y + ROW - 1, i == (int) s.value ? 0xFF4A78C8 : 0xFF2A3040);
                        write(context, s.options[i], x + 15, y + 3, 0xFFFFFFFF);
                        y += ROW;
                    }
                }
                String key = m.key < 0 ? "NONE" : InputUtil.Type.KEYSYM.createFromCode(m.key).getLocalizedText().getString();
                box(context, x + 3, y, x + W - 3, y + ROW - 1, 0xF02C3550);
                write(context, binding == m ? "Press a key..." : "Bind: " + key, x + 7, y + 3, 0xFFFFFFFF);
                y += ROW + 4;
            }
            context.disableScissor();
        }
        box(context, width / 2 - 55, bottom() + 6, width / 2 + 55, bottom() + 22, 0xD811131A);
        context.drawCenteredTextWithShadow(textRenderer, Smooth.text(search.isEmpty() ? "Search..." : search), width / 2, bottom() + 10, 0xFF9CA3AF);
        if (moving) {
            Overlay.keys.settings.get(0).value = Math.max(0, Math.min(90, mouseX * 100f / width));
            Overlay.keys.settings.get(1).value = Math.max(0, Math.min(90, mouseY * 100f / height));
        }
        for (int i = 0; i < 5; i++) {
            box(context, 4 + i * 16, height - 26, 18 + i * 16, height - 12, java.nio.file.Files.exists(CtrlMenu.slot(i + 1)) ? 0xFF4A78C8 : 0xFF161922);
            context.drawCenteredTextWithShadow(textRenderer, Smooth.text(String.valueOf(i + 1)), 11 + i * 16, height - 23, 0xFFFFFFFF);
        }
        context.drawTextWithShadow(textRenderer, Smooth.text(status), 4, 3, 0xFF93C5FD);
        Overlay.drawKeys(context);
        context.drawCenteredTextWithShadow(textRenderer, Smooth.text(help.isEmpty() ? "LMB: toggle   ...: settings   RMB: edit value   MMB: bind key" : help), width / 2, height - 10, 0xFFE5E7EB);
    }

    private boolean overKeys(double x, double y) {
        float size = Overlay.keys.get("Size");
        double left = width * Overlay.keys.get("X") / 100, top = height * Overlay.keys.get("Y") / 100;
        return Overlay.keys.on && x >= left && x < left + Overlay.WIDTH * size && y >= top && y < top + 14 * size;
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        applyTyped();
        if (click.y() >= height - 26 && click.y() < height - 12 && click.x() >= 4 && click.x() < 84) {
            int number = (int) (click.x() - 4) / 16 + 1;
            if (click.button() == 1) {
                CtrlMenu.save(CtrlMenu.slot(number));
                status = "CFG " + number + " saved";
            } else {
                status = CtrlMenu.load(CtrlMenu.slot(number)) ? "CFG " + number + " loaded" : "CFG " + number + " is empty";
            }
            return true;
        }
        if (overKeys(click.x(), click.y())) {
            moving = true;
            return true;
        }
        if (click.y() < top() + 20 || click.y() >= bottom() - 3) return true;
        for (int c = 0; c < CATEGORIES.length; c++) {
            int x = panelX(c);
            if (click.x() < x || click.x() >= x + W) continue;
            int y = top() + 22 - scroll;
            for (Module m : Module.ALL) {
                if (!shown(m, CATEGORIES[c])) continue;
                if (click.y() >= y && click.y() < y + ROW) {
                    if (click.button() == 2) binding = m;
                    else if (click.button() == 1 || click.x() >= x + W - 15) {
                        boolean open = !m.expanded;
                        for (Module other : Module.ALL) other.expanded = false;
                        m.expanded = open;
                    }
                    else CtrlMenu.toggle(m);
                    return true;
                }
                y += ROW;
                if (!m.expanded) continue;
                for (Module.Setting s : m.settings) {
                    if (click.y() >= y && click.y() < y + SET) {
                        if (s.options != null) {
                            s.open = !s.open;
                        } else if (click.button() == 1) {
                            typing = s;
                            typed = "";
                        } else {
                            dragging = s;
                            dragX = x + 7;
                        }
                        return true;
                    }
                    y += SET;
                    if (s.options == null || !s.open) continue;
                    for (int i = 0; i < s.options.length; i++) {
                        if (click.y() >= y && click.y() < y + ROW) {
                            s.value = i;
                            s.open = false;
                            return true;
                        }
                        y += ROW;
                    }
                }
                if (click.y() >= y && click.y() < y + ROW) {
                    binding = m;
                    return true;
                }
                y += ROW + 4;
            }
        }
        return true;
    }

    @Override
    public boolean mouseReleased(Click click) {
        dragging = null;
        moving = false;
        return super.mouseReleased(click);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        if (overKeys(mouseX, mouseY)) {
            Overlay.keys.settings.get(2).change(vertical > 0 ? 1 : -1);
            return true;
        }
        scroll = Math.max(0, scroll - (int) (vertical * ROW));
        return true;
    }

    private void applyTyped() {
        if (typing != null && !typed.isEmpty()) {
            try {
                typing.value = Math.max(typing.min, Math.min(typing.max, Float.parseFloat(typed)));
            } catch (NumberFormatException ignored) {
            }
        }
        typing = null;
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        int key = input.key();
        if (binding != null) {
            binding.key = key == GLFW.GLFW_KEY_ESCAPE || key == GLFW.GLFW_KEY_DELETE ? -1 : key;
            binding.keyWasDown = true;
            binding = null;
            return true;
        }
        if (typing != null) {
            if (key >= GLFW.GLFW_KEY_0 && key <= GLFW.GLFW_KEY_9) typed += key - GLFW.GLFW_KEY_0;
            else if (key >= GLFW.GLFW_KEY_KP_0 && key <= GLFW.GLFW_KEY_KP_9) typed += key - GLFW.GLFW_KEY_KP_0;
            else if (key == GLFW.GLFW_KEY_PERIOD || key == GLFW.GLFW_KEY_KP_DECIMAL) typed += ".";
            else if (key == GLFW.GLFW_KEY_BACKSPACE && !typed.isEmpty()) typed = typed.substring(0, typed.length() - 1);
            else if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_ESCAPE) applyTyped();
            return true;
        }
        if (key >= GLFW.GLFW_KEY_A && key <= GLFW.GLFW_KEY_Z) {
            search += (char) ('a' + key - GLFW.GLFW_KEY_A);
            scroll = 0;
            return true;
        }
        if (key == GLFW.GLFW_KEY_BACKSPACE && !search.isEmpty()) {
            search = search.substring(0, search.length() - 1);
            return true;
        }
        return super.keyPressed(input);
    }

    @Override
    public void removed() {
        applyTyped();
        CtrlMenu.save();
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
