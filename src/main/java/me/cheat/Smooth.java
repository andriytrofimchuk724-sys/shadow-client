package me.cheat;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.MutableText;
import net.minecraft.text.Style;
import net.minecraft.text.StyleSpriteSource;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public final class Smooth {
    private static final Style FONT = Style.EMPTY.withFont(new StyleSpriteSource.Font(Identifier.of("shadowclient", "ui")));

    public static MutableText text(String value) {
        return Text.literal(value).setStyle(FONT);
    }

    /** Rounded rectangle drawn in real screen pixels with soft edges. */
    public static void rect(DrawContext context, int x1, int y1, int x2, int y2, float radius, int color) {
        float f = (float) MinecraftClient.getInstance().getWindow().getScaleFactor();
        int left = Math.round(x1 * f), top = Math.round(y1 * f), right = Math.round(x2 * f), bottom = Math.round(y2 * f);
        int r = (int) Math.min(radius * f, Math.min(right - left, bottom - top) / 2f);
        context.getMatrices().pushMatrix();
        context.getMatrices().scale(1 / f, 1 / f);
        context.fill(left, top + r, right, bottom - r, color);
        for (int i = 0; i < r; i++) {
            double dy = r - i - 0.5;
            double inset = r - Math.sqrt(r * r - dy * dy);
            int full = (int) Math.ceil(inset);
            int alpha = (int) ((color >>> 24) * (full - inset));
            int edge = (alpha << 24) | (color & 0xFFFFFF);
            for (int y : new int[]{top + i, bottom - 1 - i}) {
                context.fill(left + full, y, right - full, y + 1, color);
                if (full > 0 && alpha > 0) {
                    context.fill(left + full - 1, y, left + full, y + 1, edge);
                    context.fill(right - full, y, right - full + 1, y + 1, edge);
                }
            }
        }
        context.getMatrices().popMatrix();
    }
}
