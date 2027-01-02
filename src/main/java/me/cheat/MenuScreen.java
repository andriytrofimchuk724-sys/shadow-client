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

    private int panelWidth() { return Math.max(68, (int) (width * 0.14f)); }

    private int gap() { return Math.max(5, (int) (width * 0.009f)); }

    private int panelX(int column) {
        int w = panelWidth();
        int total = CATEGORIES.length * w + (CATEGORIES.length - 1) * gap();
        return (width - total) / 2 + column * (w + gap());
    }

    private int rowHeight() { return Math.max(20, (int) (height * 0.064f)); }
    // Settings stay compact; option popups use their own shorter rows.
    private int settingHeight() { return Math.max(22, (int) (height * 0.064f)); }
    private int optionHeight() { return Math.max(8, Math.min(10, (int) (height * 0.027f))); }

    private boolean isBinaryChoice(Module.Setting setting) {
        if (setting.options == null || setting.options.length != 2) return false;
        return "OFF".equalsIgnoreCase(setting.options[0])
                && "ON".equalsIgnoreCase(setting.options[1]);
    }
    private int top() { return (int) (height * 0.205f); }

    private int panelHeight() { return (int) (height * 0.60f); }

    private int bottom() {
        return top() + panelHeight();
    }

    // Dropdowns float directly below their setting row instead of consuming list height.
    // Near the panel bottom they flip above the setting so the whole menu remains visible.
    private int dropdownY(int settingY, int popupHeight) {
        int below = settingY + settingHeight() + 2;
        if (below + popupHeight <= bottom() - 4) return below;
        return Math.max(top() + 34, settingY - popupHeight - 2);
    }

    private int dropdownWidth() {
        return Math.min(panelWidth() - 16, 56);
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

    private String fitText(String value, int maxWidth) {
        if (textRenderer.getWidth(Smooth.text(value)) <= maxWidth) return value;
        String suffix = "…";
        int available = maxWidth - textRenderer.getWidth(Smooth.text(suffix));
        if (available <= 0) return "";
        StringBuilder result = new StringBuilder();
        for (int i = 0; i < value.length(); i++) {
            String next = result.toString() + value.charAt(i);
            if (textRenderer.getWidth(Smooth.text(next)) > available) break;
            result.append(value.charAt(i));
        }
        return result.length() == 0 ? "" : result + suffix;
    }

    // Tiny, clean ellipsis button. Dots are drawn geometrically so the custom font
    // cannot turn a missing glyph into empty squares.
    private void drawMoreIcon(DrawContext context, int centerX, int centerY, boolean active) {
        Smooth.rect(context, centerX - 5, centerY - 5, centerX + 5, centerY + 5,
                5.0f, active ? 0xCC345F9E : 0x553B465A);
        int dot = active ? 0xFFF3F7FF : 0xFFB7C3D5;
        for (int offset : new int[]{-2, 0, 2}) {
            Smooth.rect(context, centerX + offset, centerY, centerX + offset + 1,
                    centerY + 1, 0.5f, dot);
        }
    }

    private void drawBinarySwitch(DrawContext context, Module.Setting setting, int x, int y, int rowHeight) {
        boolean enabled = (int) setting.value == 1;
        int right = x + panelWidth() - 7;
        int left = right - 27;
        int switchTop = y + Math.max(3, (rowHeight - 12) / 2);
        box(context, left, switchTop, right, switchTop + 12,
                enabled ? 0xFF315F9E : 0xFF343B49);
        write(context, enabled ? "ON" : "OFF", left + 3, switchTop + 2,
                enabled ? 0xFFEAF4FF : 0xFFB8C0CE);
        int knobX = enabled ? right - 5 : left + 2;
        box(context, knobX, switchTop + 4, knobX + 3, switchTop + 8, 0xFFFFFFFF);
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
            context.fill(x + 12, TOP + 27, x + panelWidth() - 12, TOP + 29, 0x884A78C8);
            context.fill(x + 12, TOP + 30, x + panelWidth() - 12, TOP + 31, 0x334B5568);
            context.enableScissor(Math.max(0, x + 2), TOP + 34, Math.min(width, x + panelWidth() - 2), bottom() - 4);
            int row = rowHeight();
            int setting = settingHeight();
            int y = TOP + 38 - scroll;
            Module.Setting popupSetting = null;
            int popupX = 0, popupY = 0, popupWidth = 0;
            for (Module m : Module.ALL) {
                if (!shown(m, CATEGORIES[c])) continue;
                boolean hover = mouseX >= x && mouseX < x + panelWidth() && mouseY >= y && mouseY < y + row;
                if (m.on || hover) box(context, x + 2, y, x + panelWidth() - 2, y + row - 2, m.on ? 0xD04A78C8 : 0x503E485A);
                context.fill(x + 5, y + row - 2, x + panelWidth() - 5, y + row - 1, 0x24FFFFFF);
                context.drawTextWithShadow(textRenderer, Smooth.text(fitText(m.name, panelWidth() - 34)), x + 6, y + 6, m.on ? 0xFFFFFFFF : 0xFFB8BFCC);
                drawMoreIcon(context, x + panelWidth() - 10, y + row / 2 - 1, m.expanded || hover);
                y += row;
                if (!m.expanded) continue;
                for (Module.Setting s : m.settings) {
                    boolean over = mouseX >= x && mouseX < x + panelWidth() && mouseY >= y && mouseY < y + setting;
                    if (over) help = Labels.help(s.name);
                    box(context, x + 3, y, x + panelWidth() - 3, y + setting - 2, over ? 0xF03A4964 : 0xE5262D3B);
                    boolean binaryChoice = isBinaryChoice(s);
                    String value = s.options != null ? s.options[(int) s.value] : typing == s ? typed + "_" : number(s.value);
                    int labelSpace = binaryChoice ? panelWidth() - 46 : panelWidth() - 43;
                    String label = fitText(Labels.name(s.name), labelSpace);
                    write(context, label, x + 6, y + 4, 0xFFBFC8D8);
                    if (binaryChoice) {
                        drawBinarySwitch(context, s, x, y, setting);
                    } else if (s.options != null) {
                        int chipRight = x + panelWidth() - 7;
                        int chipLeft = chipRight - Math.min(43, panelWidth() / 2);
                        box(context, chipLeft, y + 3, chipRight, y + setting - 4,
                                s.open ? 0xFF345F99 : 0xFF30394A);
                        write(context, fitText(value, Math.max(12, chipRight - chipLeft - 10)), chipLeft + 4, y + 4, 0xFFBFD9FF);
                        // Small chevron made of pixels, not a font glyph.
                        int ax = chipRight - 7;
                        context.fill(ax, y + setting / 2 - 1, ax + 1, y + setting / 2, 0xFFD9E7FA);
                        context.fill(ax + 1, y + setting / 2, ax + 2, y + setting / 2 + 1, 0xFFD9E7FA);
                        context.fill(ax + 2, y + setting / 2 - 1, ax + 3, y + setting / 2, 0xFFD9E7FA);
                    } else {
                        int valueWidth = textRenderer.getWidth(Smooth.text(value));
                        write(context, fitText(value, panelWidth() - 45), x + panelWidth() - 7 - Math.min(valueWidth, panelWidth() - 45), y + 4, 0xFF9CC5FF);
                        int trackLeft = x + 7;
                        int trackRight = x + panelWidth() - 7;
                        float range = Math.max(0.001f, s.max - s.min);
                        int end = trackLeft + (int) ((trackRight - trackLeft) * (s.value - s.min) / range);
                        context.fill(trackLeft, y + setting - 6, trackRight, y + setting - 4, 0xFF454C5E);
                        context.fill(trackLeft, y + setting - 6, Math.max(trackLeft, end), y + setting - 4, 0xFF5B93F0);
                        box(context, end - 2, y + setting - 8, end + 2, y + setting - 2, 0xFFFFFFFF);
                    }
                    int settingY = y;
                    y += setting;
                    if (s.options != null && !binaryChoice && s.open) {
                        // Keep only one popup visible and draw it after the normal rows,
                        // so it floats over the list instead of pushing later controls down.
                        popupSetting = s;
                        popupWidth = dropdownWidth();
                        popupX = x + panelWidth() - 8 - popupWidth;
                        popupY = dropdownY(settingY, optionHeight() * s.options.length + 4);
                    }
                }
                String key = m.key < 0 ? "NONE" : InputUtil.Type.KEYSYM.createFromCode(m.key).getLocalizedText().getString();
                box(context, x + 3, y, x + panelWidth() - 3, y + row - 2, 0xF02C3550);
                write(context, binding == m ? "Press a key..." : "Bind: " + key, x + 5, y + 6, 0xFFFFFFFF);
                y += row + 4;
            }
            if (popupSetting != null) {
                int optionHeight = optionHeight();
                int popupHeight = optionHeight * popupSetting.options.length + 4;
                box(context, popupX, popupY, popupX + popupWidth, popupY + popupHeight, 0xF018202D);
                for (int i = 0; i < popupSetting.options.length; i++) {
                    int optionY = popupY + 2 + i * optionHeight;
                    boolean selected = i == (int) popupSetting.value;
                    box(context, popupX + 2, optionY, popupX + popupWidth - 2,
                            optionY + optionHeight - 1,
                            selected ? 0xFF426FAE : 0xFF252D3B);
                    if (selected) {
                        context.fill(popupX + 3, optionY + 2, popupX + 4,
                                optionY + optionHeight - 3, 0xFFBBD7FF);
                    }
                    write(context, fitText(popupSetting.options[i], popupWidth - 18),
                            popupX + 8, optionY + 1,
                            selected ? 0xFFFFFFFF : 0xFFC4CCDA);
                }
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
            int y = top() + 38 - scroll;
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
                        if (isBinaryChoice(s)) {
                            s.value = (int) s.value == 0 ? 1 : 0;
                            s.open = false;
                        } else if (s.options != null) {
                            boolean shouldOpen = !s.open;
                            for (Module module : Module.ALL) {
                                for (Module.Setting otherSetting : module.settings) {
                                    if (otherSetting != s) otherSetting.open = false;
                                }
                            }
                            s.open = shouldOpen;
                        } else if (click.button() == 1) {
                            typing = s;
                            typed = "";
                        } else {
                            dragging = s;
                            dragX = x + 7;
                        }
                        return true;
                    }
                    int settingY = y;
                    y += setting;
                    if (s.options == null || isBinaryChoice(s) || !s.open) continue;
                    int optionHeight = optionHeight();
                    int popupY = dropdownY(settingY, optionHeight * s.options.length + 4);
                    for (int i = 0; i < s.options.length; i++) {
                        int optionY = popupY + 2 + i * optionHeight;
                        int popupWidth = dropdownWidth();
                        int popupX = x + panelWidth() - 8 - popupWidth;
                        if (click.x() >= popupX && click.x() < popupX + popupWidth
                                && click.y() >= optionY && click.y() < optionY + optionHeight - 1) {
                            s.value = i;
                            s.open = false;
                            return true;
                        }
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
