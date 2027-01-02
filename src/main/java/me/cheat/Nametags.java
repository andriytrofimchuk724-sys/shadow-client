package me.cheat;

import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.scoreboard.AbstractTeam;
import net.minecraft.text.Text;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Compact player nametags. Uses only information present in the client world state. */
final class Nametags {
    private static final int PANEL = 0xA90B101A;
    private static final int WHITE = 0xFFF4F7FF;
    private static final int MUTED = 0xFFB7C4D8;
    private static final int BLUE = 0xFF8FC5FF;
    private static final int GREEN = 0xFF68E0A0;
    private static final int YELLOW = 0xFFFFD166;
    private static final int RED = 0xFFFF7373;

    private Nametags() {}

    static void register() {
        WorldRenderEvents.AFTER_ENTITIES.register(Nametags::render);
    }

    private static void render(WorldRenderContext context) {
        Module module = CtrlMenu.nametags;
        if (!module.on) return;

        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.world == null || client.currentScreen != null) return;

        VertexConsumerProvider consumers = context.consumers();
        if (consumers == null) return;

        var camera = client.gameRenderer.getCamera();
        Vec3d cameraPos = camera.getCameraPos();
        MatrixStack matrices = context.matrices();
        float range = module.get("Range");
        double maxDistanceSq = range * range;

        for (PlayerEntity target : client.world.getPlayers()) {
            if (target == client.player || target.isRemoved() || !target.isAlive()) continue;

            Vec3d targetPos = target.getEntityPos();
            double distanceSq = cameraPos.squaredDistanceTo(targetPos);
            if (distanceSq > maxDistanceSq) continue;

            List<TagLine> lines = buildLines(target, module, Math.sqrt(distanceSq));
            if (lines.isEmpty()) continue;

            matrices.push();
            matrices.translate(
                    targetPos.x - cameraPos.x,
                    targetPos.y + target.getHeight() + 0.28 - cameraPos.y,
                    targetPos.z - cameraPos.z
            );
            matrices.multiply(camera.getRotation());
            matrices.scale(-0.025f, -0.025f, 0.025f);

            MatrixStack.Entry entry = matrices.peek();
            var matrix = entry.getPositionMatrix();
            TextRenderer textRenderer = client.textRenderer;
            int y = 0;
            for (TagLine line : lines) {
                int width = textRenderer.getWidth(line.text());
                textRenderer.draw(
                        line.text(),
                        -width / 2.0f,
                        y,
                        line.color(),
                        true,
                        matrix,
                        consumers,
                        TextRenderer.TextLayerType.SEE_THROUGH,
                        PANEL,
                        LightmapTextureManager.MAX_LIGHT_COORDINATE
                );
                y -= 10;
            }
            matrices.pop();
        }
    }

    private static List<TagLine> buildLines(PlayerEntity player, Module module, double distance) {
        List<TagLine> lines = new ArrayList<>(4);

        String name = player.getName().getString();
        if (module.get("Rank") >= 0.5f) {
            AbstractTeam team = player.getScoreboardTeam();
            Text decorated = team == null ? player.getName() : team.decorateName(player.getName());
            name = decorated.getString();
        }
        lines.add(new TagLine(trim(name, 30), WHITE));

        StringBuilder stats = new StringBuilder();
        int statsColor = BLUE;
        if (module.get("Health") >= 0.5f) {
            float health = Math.max(0, player.getHealth() + player.getAbsorptionAmount());
            float maxHealth = Math.max(1, player.getMaxHealth());
            float ratio = Math.min(1, health / maxHealth);
            statsColor = ratio > 0.6f ? GREEN : ratio > 0.3f ? YELLOW : RED;
            stats.append(String.format(Locale.ROOT, "HP %.1f", health));
        }
        if (module.get("Armor") >= 0.5f) {
            if (!stats.isEmpty()) stats.append("   ");
            stats.append("ARM ").append(player.getArmor());
        }
        if (!stats.isEmpty()) lines.add(new TagLine(stats.toString(), statsColor));

        if (module.get("Items") >= 0.5f) {
            String offhand = itemLabel(player.getOffHandStack());
            String mainhand = itemLabel(player.getMainHandStack());
            String itemText = "";
            if (!offhand.isEmpty()) itemText = "OFF " + offhand;
            if (!mainhand.isEmpty()) itemText += (itemText.isEmpty() ? "" : "   ") + "HAND " + mainhand;
            if (!itemText.isEmpty()) lines.add(new TagLine(itemText, MUTED));
        }

        if (module.get("Distance") >= 0.5f) {
            lines.add(new TagLine(String.format(Locale.ROOT, "%.1fm", distance), MUTED));
        }

        return lines;
    }

    private static String itemLabel(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return "";
        String label;
        if (stack.isOf(Items.TOTEM_OF_UNDYING)) label = "TOTEM";
        else if (stack.isOf(Items.ENDER_PEARL)) label = "PEARL";
        else if (stack.isOf(Items.END_CRYSTAL)) label = "CRYSTAL";
        else if (stack.isOf(Items.GOLDEN_APPLE) || stack.isOf(Items.ENCHANTED_GOLDEN_APPLE)) label = "GAPPLE";
        else label = trim(stack.getName().getString().toUpperCase(Locale.ROOT), 12);
        return label + " x" + stack.getCount();
    }

    private static String trim(String text, int maxChars) {
        if (text.length() <= maxChars) return text;
        return text.substring(0, Math.max(1, maxChars - 1)) + "…";
    }

    private record TagLine(String text, int color) {}
}
