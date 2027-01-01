package me.cheat;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

public class MenuScreen extends Screen {
    private static final String[] CATEGORIES = {"CombatA", "CombatB", "Movement", "Render", "Player", "Utility"};
    private static final String[] TITLES = {"Combat", "Combat", "Movement", "Visuals", "Player", "Utility"};
    private String help = "";
    private Module binding;
    private Module.Setting dragging, typing;
    private int dragX, scroll;
    private String typed = "", search = "", status = "CFG: LMB load, RMB save";
    private boolean moving;

    public MenuScreen() {
        super(Text.literal("Shadow Client"));
    }

    private int panelWidth() { return Math.max(58, (int) (width * 0.115f)); }

    private int gap() { return Math.max(4, (int) (width * 0.010f)); }

    private int panelX(int column) {
        int w = panelWidth();
        int total = CATEGORIES.length * w + (CATEGORIES.length - 1) * gap();
        return (width - total) / 2 + column * (w + gap());
    }

    private int rowHeight() { return Math.max(18, (int) (height * 0.060f)); }
    private int settingHeight() { return Math.max(16, (int) (height * 0.045f)); }
    private int top() { return (int) (height * 0.235f); }

    private int panelHeight() { return (int) (height * 0.545f); }

    private int bottom() {
        return top() + panelHeight();
    }

    private static String number(float v) {
        return v == (int) v ? String.valueOf((int) v) : String.valueOf(v);
    }

    private boolean shown(Module m, String category) {
        boolean categoryMatch;
        if (category.equals("CombatA") || category.equals("CombatB")) {
            if (!m.category.equals("Combat")) return false;
            int combatIndex = 0;
            for (Module item : Module.ALL) {
                if (item.category.equals("Combat")) {
                    if (item == m) break;
                    combatIndex++;
                }
            }
            categoryMatch = category.equals("CombatA") ? combatIndex < 6 : combatIndex >= 6;
        } else {
            categoryMatch = m.category.equals(category);
        }
        return categoryMatch && m.name.toLowerCase().contains(search);
    }

    private static void box(DrawContext context, int x1, int y1, int x2, int y2, int color) {
        Smooth.rect(context, x1, y1, x2, y2, y2 - y1 > 40 ? 8 : 4, color);
    }

    private void write(DrawContext context, String value, int x, int y, int color) {
        context.drawText(textRenderer, Smooth.text(value), x, y, color, false);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, width, height, 0x99000000); // Avoid duplicate vanilla blur pass
        help = "";
        if (dragging != null) {
            float part = Math.max(0, Math.min(1, (mouseX - dragX) / (float) (panelWidth() - 14)));
            float raw = part * (dragging.max - dragging.min);
            dragging.value = dragging.min + Math.round(raw / dragging.step) * dragging.step;
        }
        for (int c = 0; c < CATEGORIES.length; c++) {
            int x = panelX(c);
            int TOP = top();
            box(context, x, TOP, x + panelWidth(), bottom(), 0xD90B0D12);
            context.drawCenteredTextWithShadow(textRenderer, Smooth.text(TITLES[c]), x + panelWidth() / 2, TOP + 12, 0xFFF4F6FC);
            context.fill(x + 14, TOP + 25, x + panelWidth() - 14, TOP + 27, 0x665D6474);
            context.enableScissor(Math.max(0, x + 2), TOP + 30, Math.min(width, x + panelWidth() - 2), bottom() - 4);
            int row = rowHeight();
            int setting = settingHeight();
            int y = TOP + 35 - scroll;
            for (Module m : Module.ALL) {
                if (!shown(m, CATEGORIES[c])) continue;
                boolean hover = mouseX >= x && mouseX < x + panelWidth() && mouseY >= y && mouseY < y + row;
                if (m.on || hover) box(context, x + 2, y, x + panelWidth() - 2, y + row - 2, m.on ? 0xD04A78C8 : 0x503E485A);
                context.fill(x + 5, y + row - 2, x + panelWidth() - 5, y + row - 1, 0x24FFFFFF);
                context.drawTextWithShadow(textRenderer, Smooth.text(m.name), x + 5, y + 6, m.on ? 0xFFFFFFFF : 0xFFB8BFCC);
                context.drawTextWithShadow(textRenderer, Smooth.text("..."), x + panelWidth() - 15, y + 5, 0xFFD5DCE8);
                y += row;
                if (!m.expanded) continue;
                for (Module.Setting s : m.settings) {
                    boolean over = mouseX >= x && mouseX < x + panelWidth() && mouseY >= y && mouseY < y + setting;
                    if (over) help = Labels.help(s.name);
                    box(context, x + 3, y, x + panelWidth() - 3, y + setting - 2, over ? 0xF03A4964 : 0xE5262D3B);
                    String value = s.options != null ? s.options[(int) s.value] : typing == s ? typed + "_" : number(s.value);
                    write(context, Labels.name(s.name), x + 5, y + 5, 0xFFB6BCC8);
                    int right = x + panelWidth() - 18 - textRenderer.getWidth(Smooth.text(value));
                    if (s.options != null && textRenderer.getWidth(Smooth.text(Labels.name(s.name) + value)) > panelWidth() - 36) {
                        write(context, value, x + 5, y + 13, 0xFF8DBBFF);
                    } else {
                        write(context, value, right, y + 8, 0xFF8DBBFF);
                    }
                    if (s.options == null) {
                        int end = x + 2 + (int) ((panelWidth() - 4) * (s.value - s.min) / (s.max - s.min));
                        context.fill(x + 5, y + 22, x + panelWidth() - 5, y + 24, 0xFF454C5E);
                        context.fill(x + 18, y + 29, end, y + 31, 0xFF5B93F0);
                        box(context, end - 2, y + 20, end + 2, y + 26, 0xFFFFFFFF);
                    }
                    y += setting;
                    if (s.options == null || !s.open) continue;
                    for (int i = 0; i < s.options.length; i++) {
                        box(context, x + 3, y, x + panelWidth() - 3, y + row - 1, i == (int) s.value ? 0xFF4A78C8 : 0xFF2A3040);
                        write(context, s.options[i], x + 5, y + 3, 0xFFFFFFFF);
                        y += row;
                    }
                }
                String key = m.key < 0 ? "NONE" : InputUtil.Type.KEYSYM.createFromCode(m.key).getLocalizedText().getString();
                box(context, x + 3, y, x + panelWidth() - 3, y + row - 2, 0xF02C3550);
                write(context, binding == m ? "Press a key..." : "Bind: " + key, x + 5, y + 6, 0xFFFFFFFF);
                y += row + 4;
            }
            context.disableScissor();
        }
        box(context, width / 2 - Math.min(140, width / 2 - 12), bottom() + 7, width / 2 + Math.min(140, width / 2 - 12), bottom() + 34, 0xD811131A);
        context.drawCenteredTextWithShadow(textRenderer, Smooth.text(search.isEmpty() ? "Search..." : search), width / 2, bottom() + 18, 0xFFB8C4D8);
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
        context.drawCenteredTextWithShadow(textRenderer, Smooth.text(help.isEmpty() ? "LMB: toggle module    ...: settings    MMB: bind key    Scroll: list" : help), width / 2, height - 8, 0xFFE5E7EB);
    }

    private boolean overKeys(double x, double y) {
        float size = Overlay.keys.get("Size");
        double left = width * Overlay.keys.get("X") / 100, top = height * Overlay.keys.get("Y") / 100;
        return Overlay.keys.on && x >= left && x < left + Overlay.WIDTH * size && y >= top && y < top + 14 * size;
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        applyTyped();
        int row = rowHeight();
        int setting = settingHeight();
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
        if (click.y() < top() + 30 || click.y() >= bottom() - 3) return true;
        for (int c = 0; c < CATEGORIES.length; c++) {
            int x = panelX(c);
            if (click.x() < x || click.x() >= x + panelWidth()) continue;
            int y = top() + 35 - scroll;
            for (Module m : Module.ALL) {
                if (!shown(m, CATEGORIES[c])) continue;
                if (click.y() >= y && click.y() < y + row) {
                    if (click.button() == 2) binding = m;
                    else if (click.button() == 1 || click.x() >= x + panelWidth() - 35) {
                        boolean open = !m.expanded;
                        for (Module other : Module.ALL) other.expanded = false;
                        m.expanded = open;
                    }
                    else CtrlMenu.toggle(m);
                    return true;
                }
                y += row;
                if (!m.expanded) continue;
                for (Module.Setting s : m.settings) {
                    if (click.y() >= y && click.y() < y + setting) {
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
                    y += setting;
                    if (s.options == null || !s.open) continue;
                    for (int i = 0; i < s.options.length; i++) {
                        if (click.y() >= y && click.y() < y + row) {
                            s.value = i;
                            s.open = false;
                            return true;
                        }
                        y += row;
                    }
                }
                if (click.y() >= y && click.y() < y + row) {
                    binding = m;
                    return true;
                }
                y += row + 4;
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
        scroll = Math.max(0, scroll - (int) (vertical * rowHeight()));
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
