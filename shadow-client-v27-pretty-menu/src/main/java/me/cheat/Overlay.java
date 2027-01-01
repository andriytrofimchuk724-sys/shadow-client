package me.cheat;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

import java.util.ArrayList;
import java.util.List;

public class Overlay {
    private record Note(String text, int color, long until) {}

    static final Module keys = new Module("Render", "HotKeys").set("X", 2, 0, 90, 1).set("Y", 30, 0, 90, 1).set("Size", 1, 0.5f, 2, 0.1f);
    static final Module notify = new Module("Render", "Notify").set("Time", 2, 1, 10, 1).set("Height", 60, 40, 200, 5);
    private static final List<Note> notes = new ArrayList<>();
    static final int WIDTH = 100;

    static void push(Module m) {
        if (!notify.on && m != notify) return;
        notes.add(new Note(m.name + (m.on ? " ON" : " OFF"), m.on ? 0xFF4ADE80 : 0xFFF87171,
                System.currentTimeMillis() + (long) (notify.get("Time") * 1000)));
        if (notes.size() > 5) notes.remove(0);
    }

    static void drawKeys(DrawContext context) {
        if (!keys.on) return;
        MinecraftClient client = MinecraftClient.getInstance();
        float scale = keys.get("Size");
        context.getMatrices().pushMatrix();
        context.getMatrices().translate(context.getScaledWindowWidth() * keys.get("X") / 100,
                context.getScaledWindowHeight() * keys.get("Y") / 100);
        context.getMatrices().scale(scale, scale);
        Smooth.rect(context, 0, 0, WIDTH, 14, 4, 0xE011131A);
        context.drawTextWithShadow(client.textRenderer, Smooth.text("Hot Keys"), 4, 3, 0xFFC4B5FD);
        int y = 15;
        for (Module m : Module.ALL) {
            if (!m.on || m.key < 0 || m == keys || m == notify) continue;
            String key = m.key < 0 ? "-" : net.minecraft.client.util.InputUtil.Type.KEYSYM.createFromCode(m.key).getLocalizedText().getString();
            Smooth.rect(context, 0, y, WIDTH, y + 11, 3, 0xC011131A);
            context.drawTextWithShadow(client.textRenderer, Smooth.text(m.name), 4, y + 2, 0xFFFFFFFF);
            String tag = "[" + key + "]";
            context.drawTextWithShadow(client.textRenderer, Smooth.text(tag), WIDTH - 3 - client.textRenderer.getWidth(Smooth.text(tag)), y + 2, 0xFF93C5FD);
            y += 11;
        }
        context.getMatrices().popMatrix();
    }

    static void drawNotes(DrawContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        notes.removeIf(n -> n.until < System.currentTimeMillis());
        int y = context.getScaledWindowHeight() - (int) notify.get("Height");
        int center = context.getScaledWindowWidth() / 2;
        for (int i = notes.size() - 1; i >= 0; i--) {
            Note n = notes.get(i);
            // плавне зникнення в останні 300 мс
            float fade = Math.max(0.05f, Math.min(1, (n.until - System.currentTimeMillis()) / 300f));
            int split = n.text.lastIndexOf(' ');
            var name = Smooth.text(n.text.substring(0, split));
            var state = Smooth.text(n.text.substring(split + 1));
            int nameWidth = client.textRenderer.getWidth(name);
            int total = nameWidth + 6 + client.textRenderer.getWidth(state) + 22;
            int x = center - total / 2;
            Smooth.rect(context, x, y - 4, x + total, y + 13, 7, ((int) (216 * fade) << 24) | 0x11131A);
            int alpha = (int) (255 * fade) << 24;
            Smooth.rect(context, x + 6, y + 2, x + 11, y + 7, 2.5f, alpha | (n.color & 0xFFFFFF));
            context.drawTextWithShadow(client.textRenderer, name, x + 15, y, alpha | 0xFFFFFF);
            context.drawTextWithShadow(client.textRenderer, state, x + 21 + nameWidth, y, alpha | (n.color & 0xFFFFFF));
            y -= 20;
        }
    }
}
