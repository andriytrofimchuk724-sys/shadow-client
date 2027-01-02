package me.cheat;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.DeathScreen;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.util.InputUtil;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.decoration.EndCrystalEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.packet.c2s.play.ClientCommandC2SPacket;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.glfw.GLFW;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public class CtrlMenu implements ClientModInitializer {
    static final Module aura = new Module("Combat", "KillAura").set("Range", 3, 2, 3, 0.25f).set("Turn", 8, 0, 30, 2).set("Sort", 0, 0, 1, 1).set("Mobs", 0, 0, 1, 1).set("Sword", 1, 0, 1, 1);
    static final Module aim = new Module("Combat", "AimBot").set("Range", 6, 3, 12, 1).set("Speed", 8, 2, 40, 2).set("FOV", 90, 30, 360, 30);
    static final Module crystal = new Module("Combat", "AutoCrystal").set("Delay", 2, 1, 20, 1).set("MinHP", 6, 0, 20, 1);
    static final Module totem = new Module("Combat", "AutoTotem").set("HP", 10, 1, 36, 1).set("Crystal", 6, 0, 12, 1).set("Mode", 0, 0, 1, 1);
    static final Module gapple = new Module("Combat", "AutoGapple").set("HP", 12, 1, 20, 1);
    static final Module fly = new Module("Movement", "Fly").set("Speed", 1, 1, 5, 1);
    static final Module sprint = new Module("Movement", "AutoSprint");
    static final Module bhop = new Module("Movement", "BunnyHop");
    static final Module walk = new Module("Movement", "AutoWalk");
    static final Module bright = new Module("Render", "Fullbright");
    static final Module weather = new Module("Render", "NoWeather");
    static final Module esp = new Module("Render", "ESP").set("Effect", 0, 0, 4, 1).set("Color", 4, 0, 5, 1).set("Wall", 1, 0, 5, 1);
    static final Module nametags = new Module("Render", "NameTags")
            .set("Range", 64, 8, 128, 8)
            .set("Health", 1, 0, 1, 1)
            .set("Armor", 1, 0, 1, 1)
            .set("Items", 1, 0, 1, 1)
            .set("Rank", 1, 0, 1, 1)
            .set("Distance", 1, 0, 1, 1);
    static final Module respawn = new Module("Player", "AutoRespawn");
    static final Module eat = new Module("Player", "AutoEat").set("Food", 14, 1, 19, 1);
    static final Module afk = new Module("Utility", "AntiAFK");
    static final Module crystalAura = new Module("Combat", "CrystalAura").set("Radius", 4.5f, 2, 4.5f, 0.5f).set("MinHP", 8, 0, 20, 1).set("SelfDist", 3, 0, 6, 0.5f).set("SaveRes", 1, 0, 1, 1).set("Delay", 4, 1, 20, 1);

    static final Module trigger = new Module("Combat", "TriggerBot");
    static final Module weapon = new Module("Combat", "AutoWeapon");
    static final Module spider = new Module("Movement", "Spider");
    static final Module glide = new Module("Movement", "Glide");
    static final Module airJump = new Module("Movement", "AirJump");
    static final Module jesus = new Module("Movement", "Jesus");
    static final Module sneak = new Module("Player", "AutoSneak");

    static final Module bow = new Module("Combat", "AutoBow").set("Charge", 20, 5, 20, 1);
    static final Module bowAim = new Module("Combat", "BowAim").set("Range", 30, 10, 50, 5);
    static final Module web = new Module("Combat", "AutoWeb").set("Range", 4, 2, 4.5f, 0.5f).set("Count", 2, 1, 10, 1).set("Delay", 2, 1, 10, 1).set("NoSelf", 1, 0, 1, 1);

    static final Module hole = new Module("Player", "SelfHole");
    static final Module noKnock = new Module("Combat", "NoKnockback");
    private int holeY = Integer.MIN_VALUE;
    public static boolean mining;
    private static Entity lookTarget;
    private static float lookSpeed;
    private static long lastFrame;
    private BlockPos obsidian;
    private int obsidianSlot, crystalTicks;
    private boolean placed;
    private float startYaw, startPitch;

    private boolean jumpWasDown;
    private boolean ctrlWasDown, engaged, eating;
    private int ticks;

    @Override
    public void onInitializeClient() {
        Overlay.keys.on = true;
        Overlay.notify.on = true;
        aura.choices("Sort", "Nearest", "Low HP");
        for (String name : new String[]{"Mobs", "Sword"}) aura.choices(name, "OFF", "ON");
        crystalAura.choices("SaveRes", "OFF", "ON");
        web.choices("NoSelf", "OFF", "ON");
        esp.choices("Effect", "OFF", "Flame", "Soul", "Heart", "Rod");
        for (String name : new String[]{"Color", "Wall"}) esp.choices(name, "White", "Red", "Green", "Blue", "Purple", "Rainbow");
        for (String name : new String[]{"Health", "Armor", "Items", "Rank", "Distance"}) nametags.choices(name, "OFF", "ON");
        totem.choices("Mode", "Smart", "Always");
        Nametags.register();
        load(file());
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
        ClientTickEvents.START_CLIENT_TICK.register(client -> {
            ClientPlayerEntity p = client.player;
            if (p == null || !noKnock.on || p.hurtTime < 8) return;
            Vec3d speed = p.getVelocity();
            boolean keepY = aura.on || client.options.jumpKey.isPressed();
            p.setVelocity(0, keepY ? speed.y : Math.min(speed.y, 0), 0);
        });
        UseBlockCallback.EVENT.register((user, world, hand, hit) -> {
            if (world.isClient() && crystal.on && hand == Hand.MAIN_HAND && user.getMainHandStack().isOf(Items.OBSIDIAN)) {
                obsidian = hit.getBlockPos().offset(hit.getSide());
                obsidianSlot = user.getInventory().getSelectedSlot();
                startYaw = user.getYaw();
                startPitch = user.getPitch();
                crystalTicks = 0;
                placed = false;
            }
            return ActionResult.PASS;
        });
        HudRenderCallback.EVENT.register((context, counter) -> {
            MinecraftClient client = MinecraftClient.getInstance();
            frame(client, counter.getTickProgress(false));
            if (client.player == null || client.currentScreen != null) return;
            Overlay.drawKeys(context);
            Overlay.drawNotes(context);
        });
    }

    public static int outlineColor(Entity entity) {
        ClientPlayerEntity self = MinecraftClient.getInstance().player;
        boolean hidden = self != null && !self.canSee(entity);
        int pick = (int) esp.get(hidden ? "Wall" : "Color");
        int[] colors = {0xFFFFFF, 0xFF3B3B, 0x3BFF6A, 0x3B9DFF, 0xB46CFF};
        if (pick < 5) return colors[pick];
        return java.awt.Color.HSBtoRGB((System.currentTimeMillis() % 3000) / 3000f, 0.8f, 1) & 0xFFFFFF;
    }

    public static boolean outlined(Entity entity) {
        return esp.on && entity instanceof PlayerEntity && entity != MinecraftClient.getInstance().player;
    }

    static void toggle(Module m) {
        m.on = !m.on;
        Overlay.push(m);
        MinecraftClient client = MinecraftClient.getInstance();
        ClientPlayerEntity player = client.player;
        if (m.on || player == null) return;
        if (m == fly) {
            player.getAbilities().setFlySpeed(0.05f);
            if (!player.isCreative() && !player.isSpectator()) {
                player.getAbilities().allowFlying = false;
                player.getAbilities().flying = false;
            }
        }
        if (m == bright) player.removeStatusEffect(StatusEffects.NIGHT_VISION);
        if (m == walk) client.options.forwardKey.setPressed(false);
        if (m == sneak) client.options.sneakKey.setPressed(false);
        if (m == crystalAura) mining = false;
    }

    private void tick(MinecraftClient client) {
        boolean ctrl = InputUtil.isKeyPressed(client.getWindow(), GLFW.GLFW_KEY_LEFT_CONTROL);
        ClientPlayerEntity player = client.player;
        if (player != null && client.currentScreen == null) {
            if (ctrl && !ctrlWasDown) client.setScreen(new MenuScreen());
            for (Module m : Module.ALL) {
                boolean down = m.key >= 0 && InputUtil.isKeyPressed(client.getWindow(), m.key);
                if (down && !m.keyWasDown) toggle(m);
                m.keyWasDown = down;
            }
        }
        ctrlWasDown = ctrl;
        if (player == null) return;

        if (respawn.on && client.currentScreen instanceof DeathScreen) {
            player.requestRespawn();
            client.setScreen(null);
        }

        engaged = false;
        if (totem.on && player.isAlive() && player.currentScreenHandler == player.playerScreenHandler) totem(client, player);
        lookTarget = null;
        mining = false;
        if (client.currentScreen == null && player.isUsingItem() && player.getActiveItem().isOf(Items.BOW)) {
            if (bowAim.on) {
                PlayerEntity target = nearest(client, player, bowAim.get("Range"), 120);
                if (target != null) {
                    double d = player.distanceTo(target);
                    face(player, target.getEyePos().add(0, d * d * 0.004, 0), 20);
                }
            }
            if (bow.on && player.getItemUseTime() >= bow.get("Charge")) client.interactionManager.stopUsingItem(player);
        }
        ticks++;
        if (client.currentScreen == null && player.isAlive()) {
            useFood(client, player);
            if (aura.on) killAura(client, player);
            if (crystalAura.on && !eating && !hole.on) crystalAura(client, player);
            if (hole.on) selfHole(client, player);
            else holeY = Integer.MIN_VALUE;
            if (!eating) {
                if (crystal.on) crystals(client, player);
                if (aim.on) aimBot(client, player);
                if (web.on && ticks % (int) web.get("Delay") == 0) autoWeb(client, player);
                if (trigger.on && client.targetedEntity instanceof PlayerEntity victim
                        && player.getAttackCooldownProgress(0) >= 1) {
                    client.interactionManager.attackEntity(player, victim);
                    player.swingHand(Hand.MAIN_HAND);
                }
                if (weapon.on && (engaged || client.targetedEntity instanceof PlayerEntity)) {
                    for (int i = 0; i < 9; i++) {
                        if (player.getInventory().getStack(i).isIn(ItemTags.SWORDS)) {
                            player.getInventory().setSelectedSlot(i);
                            break;
                        }
                    }
                }
            }
        }

        Vec3d v = player.getVelocity();
        if (spider.on && player.horizontalCollision) player.setVelocity(v.x, 0.2, v.z);
        if (glide.on && !player.isOnGround() && v.y < -0.1) player.setVelocity(v.x, -0.1, v.z);
        if (jesus.on && player.isTouchingWater() && !player.isSneaking()) player.setVelocity(v.x, 0.1, v.z);
        boolean jump = client.options.jumpKey.isPressed();
        if (airJump.on && jump && !jumpWasDown && !player.isOnGround()) player.jump();
        jumpWasDown = jump;
        if (sneak.on) client.options.sneakKey.setPressed(true);
        if (fly.on) {
            player.getAbilities().allowFlying = true;
            player.getAbilities().setFlySpeed(0.05f * fly.get("Speed"));
        }
        if (bright.on) player.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION, 400, 0, false, false, false));
        if (walk.on) client.options.forwardKey.setPressed(true);
        boolean moving = player.input.hasForwardMovement() && !player.horizontalCollision;
        if (sprint.on && moving && !engaged) player.setSprinting(true);
        if (bhop.on && moving && !engaged && player.isOnGround()) player.jump();
        if (weather.on) client.world.setRainGradient(0);
        if (esp.on && esp.get("Effect") > 0 && ticks % 4 == 0) effects(client, player);
        if (afk.on && ticks % 200 == 0) player.swingHand(Hand.MAIN_HAND);
    }

    private static float health(ClientPlayerEntity player) {
        return player.getHealth() + player.getAbsorptionAmount();
    }

    private PlayerEntity nearest(MinecraftClient client, ClientPlayerEntity player, double range, float fov) {
        PlayerEntity target = null;
        double best = range * range;
        for (PlayerEntity other : client.world.getPlayers()) {
            double d = player.squaredDistanceTo(other);
            if (other == player || !other.isAlive() || other.isSpectator() || other.isCreative()
                    || d > best || !player.canSee(other)) continue;
            Vec3d to = other.getEyePos().subtract(player.getEyePos());
            float yaw = (float) Math.toDegrees(Math.atan2(to.z, to.x)) - 90;
            if (Math.abs(MathHelper.wrapDegrees(yaw - player.getYaw())) > fov / 2) continue;
            target = other;
            best = d;
        }
        return target;
    }

    /** Turns toward the point by at most speed degrees; returns true once the crosshair is close. */
    private static boolean face(ClientPlayerEntity player, Vec3d point, float speed) {
        Vec3d to = point.subtract(player.getEyePos());
        float yaw = (float) Math.toDegrees(Math.atan2(to.z, to.x)) - 90;
        float pitch = (float) -Math.toDegrees(Math.atan2(to.y, Math.sqrt(to.x * to.x + to.z * to.z)));
        float dy = MathHelper.wrapDegrees(yaw - player.getYaw());
        float dp = pitch - player.getPitch();
        player.setYaw(player.getYaw() + MathHelper.clamp(dy, -speed, speed));
        player.setPitch(player.getPitch() + MathHelper.clamp(dp, -speed, speed));
        return Math.abs(dy) - speed < 10 && Math.abs(dp) - speed < 20;
    }

    private void aimBot(MinecraftClient client, ClientPlayerEntity player) {
        PlayerEntity target = nearest(client, player, aim.get("Range"), aim.get("FOV"));
        if (target != null) {
            lookTarget = target;
            lookSpeed = aim.get("Speed");
        }
    }

    private void killAura(MinecraftClient client, ClientPlayerEntity player) {
        // Use the normal client interaction manager in both singleplayer and multiplayer.
        // Server-side rules and protections remain authoritative.
        if (client.world == null || client.interactionManager == null || player.isSpectator() || !player.isAlive()) return;
        if (eating || player.isUsingItem() || player.isTouchingWater()
                || player.isClimbing() || player.getAbilities().flying) return;

        double reach = aura.get("Range") * aura.get("Range");
        LivingEntity target = null;
        double best = Double.MAX_VALUE;
        for (LivingEntity entity : client.world.getEntitiesByClass(LivingEntity.class,
                player.getBoundingBox().expand(aura.get("Range")), e -> e != player && e.isAlive())) {
            boolean allowedTarget = entity instanceof PlayerEntity other
                    ? !other.isCreative() && !other.isSpectator()
                    : aura.get("Mobs") > 0 && entity instanceof MobEntity;
            double distance = entity.getBoundingBox().squaredMagnitude(player.getEyePos());
            if (!allowedTarget || distance > reach || !player.canSee(entity)) continue;

            double score = aura.get("Sort") > 0 ? entity.getHealth() : distance;
            if (score < best) {
                best = score;
                target = entity;
            }
        }
        if (target == null) return;

        engaged = true;
        if (aura.get("Turn") > 0) {
            lookTarget = target;
            lookSpeed = aura.get("Turn");
        }
        if (aura.get("Sword") > 0) {
            for (int slot = 0; slot < 9; slot++) {
                if (player.getInventory().getStack(slot).isIn(ItemTags.SWORDS)) {
                    player.getInventory().setSelectedSlot(slot);
                    break;
                }
            }
        }

        // Attack only at the normal, fully charged vanilla attack cooldown.
        if (player.getAttackCooldownProgress(0) < 1.0f) return;
        client.interactionManager.attackEntity(player, target);
        player.swingHand(Hand.MAIN_HAND);
    }

    private void totem(MinecraftClient client, ClientPlayerEntity player) {
        if (player.getOffHandStack().isOf(Items.TOTEM_OF_UNDYING)) return;
        double near = totem.get("Crystal");
        boolean danger = near > 0 && !client.world.getEntitiesByClass(EndCrystalEntity.class,
                player.getBoundingBox().expand(near), e -> player.distanceTo(e) <= near).isEmpty();
        if (totem.get("Mode") == 0 && !danger && health(player) > totem.get("HP")) return;
        for (int i = 0; i < 36; i++) {
            if (!player.getInventory().getStack(i).isOf(Items.TOTEM_OF_UNDYING)) continue;
            int slot = i < 9 ? i + 36 : i;
            client.interactionManager.clickSlot(player.playerScreenHandler.syncId, slot, 40, SlotActionType.SWAP, player);
            return;
        }
    }

    private void useFood(MinecraftClient client, ClientPlayerEntity player) {
        boolean needGapple = gapple.on && health(player) <= gapple.get("HP");
        boolean needFood = eat.on && player.getHungerManager().getFoodLevel() <= eat.get("Food");
        if (needGapple || needFood) {
            for (int i = 0; i < 9; i++) {
                ItemStack stack = player.getInventory().getStack(i);
                boolean golden = stack.isOf(Items.GOLDEN_APPLE) || stack.isOf(Items.ENCHANTED_GOLDEN_APPLE);
                if (needGapple ? !golden : golden || !stack.contains(DataComponentTypes.FOOD)) continue;
                player.getInventory().setSelectedSlot(i);
                client.options.useKey.setPressed(true);
                eating = true;
                return;
            }
        }
        if (eating) {
            client.options.useKey.setPressed(false);
            eating = false;
        }
    }

    private void crystals(MinecraftClient client, ClientPlayerEntity player) {
        if (obsidian == null) return;
        if (++crystalTicks > 30) {
            finishCrystal(player);
            return;
        }
        if (crystalTicks % (int) crystal.get("Delay") != 0) return;
        if (placed) {
            for (EndCrystalEntity c : client.world.getEntitiesByClass(EndCrystalEntity.class, new Box(obsidian.up()), e -> true)) {
                face(player, c.getBoundingBox().getCenter(), 180);
                client.interactionManager.attackEntity(player, c);
                player.swingHand(Hand.MAIN_HAND);
                finishCrystal(player);
                return;
            }
            return;
        }
        if (!client.world.getBlockState(obsidian).isOf(Blocks.OBSIDIAN) || health(player) < crystal.get("MinHP")) return;
        for (int i = 0; i < 9; i++) {
            if (!player.getInventory().getStack(i).isOf(Items.END_CRYSTAL)) continue;
            player.getInventory().setSelectedSlot(i);
            Vec3d top = Vec3d.ofCenter(obsidian).add(0, 0.5, 0);
            face(player, top, 180);
            client.interactionManager.interactBlock(player, Hand.MAIN_HAND, new BlockHitResult(top, Direction.UP, obsidian, false));
            player.swingHand(Hand.MAIN_HAND);
            placed = true;
            return;
        }
        obsidian = null;
    }

    private void finishCrystal(ClientPlayerEntity player) {
        player.getInventory().setSelectedSlot(obsidianSlot);
        player.setYaw(startYaw);
        player.setPitch(startPitch);
        obsidian = null;
    }

    private static void frame(MinecraftClient client, float progress) {
        long now = System.nanoTime();
        float dt = Math.min(0.05f, (now - lastFrame) / 1.0e9f);
        lastFrame = now;
        ClientPlayerEntity player = client.player;
        if (player == null || lookTarget == null || !lookTarget.isAlive() || client.currentScreen != null) return;
        Vec3d to = lookTarget.getCameraPosVec(progress).add(0, -0.5, 0).subtract(player.getCameraPosVec(progress));
        float yaw = (float) Math.toDegrees(Math.atan2(to.z, to.x)) - 90;
        float pitch = (float) -Math.toDegrees(Math.atan2(to.y, Math.sqrt(to.x * to.x + to.z * to.z)));
        float ease = 1 - (float) Math.exp(-12 * dt);
        float max = lookSpeed * 20 * dt;
        player.setYaw(player.getYaw() + MathHelper.clamp(MathHelper.wrapDegrees(yaw - player.getYaw()) * ease, -max, max));
        player.setPitch(player.getPitch() + MathHelper.clamp((pitch - player.getPitch()) * ease, -max, max));
    }

    private static boolean aligned(ClientPlayerEntity player, Vec3d point) {
        Vec3d to = point.subtract(player.getEyePos());
        float yaw = (float) Math.toDegrees(Math.atan2(to.z, to.x)) - 90;
        return Math.abs(MathHelper.wrapDegrees(yaw - player.getYaw())) < 15;
    }

    private void autoWeb(MinecraftClient client, ClientPlayerEntity player) {
        PlayerEntity target = nearest(client, player, web.get("Range"), 360);
        if (target == null) return;
        int slot = -1;
        for (int i = 0; i < 9; i++) if (player.getInventory().getStack(i).isOf(Items.COBWEB)) slot = i;
        if (slot < 0) return;

        BlockPos feet = target.getBlockPos();
        BlockPos head = feet.up();
        BlockPos[] spots = {feet, head, feet.north(), feet.south(), feet.east(), feet.west(),
                head.north(), head.south(), head.east(), head.west()};
        for (int n = 0; n < (int) web.get("Count"); n++) {
            BlockPos pos = spots[n];
            if (!client.world.isAir(pos)) continue;
            if (web.get("NoSelf") > 0 && player.getBoundingBox().intersects(new Box(pos))) continue;
            for (Direction d : Direction.values()) {
                BlockPos support = pos.offset(d);
                if (client.world.isAir(support)) continue;
                Direction side = d.getOpposite();
                Vec3d hit = Vec3d.ofCenter(support).add(Vec3d.of(side.getVector()).multiply(0.5));
                if (player.getEyePos().distanceTo(hit) > 4.5) continue;
                int previous = player.getInventory().getSelectedSlot();
                player.getInventory().setSelectedSlot(slot);
                client.interactionManager.interactBlock(player, Hand.MAIN_HAND, new BlockHitResult(hit, side, support, false));
                player.swingHand(Hand.MAIN_HAND);
                player.getInventory().setSelectedSlot(previous);
                return;
            }
        }
    }

    private void crystalAura(MinecraftClient client, ClientPlayerEntity player) {
        if (health(player) < crystalAura.get("MinHP")) return;
        double range = crystalAura.get("Radius");
        PlayerEntity target = nearest(client, player, range + 1, 360);
        if (target == null) return;
        if (crystalAura.get("SaveRes") > 0 && !client.world.getBlockState(target.getBlockPos()).isOf(Blocks.COBWEB)) return;

        BlockPos best = null;
        for (Direction d : new Direction[]{Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST}) {
            BlockPos pos = target.getBlockPos().down().offset(d);
            Vec3d above = Vec3d.ofCenter(pos.up());
            if (!client.world.isAir(pos.up()) && client.world.getEntitiesByClass(EndCrystalEntity.class, new Box(pos.up()), e -> true).isEmpty()) continue;
            if (client.world.isAir(pos.down()) || client.world.getBlockState(pos).getHardness(client.world, pos) < 0
                    && !client.world.getBlockState(pos).isOf(Blocks.BEDROCK)) continue;
            if (player.getEyePos().distanceTo(Vec3d.ofCenter(pos)) > range
                    || new Vec3d(player.getX(), player.getY(), player.getZ()).distanceTo(above) < crystalAura.get("SelfDist")) continue;
            boolean ready = client.world.getBlockState(pos).isOf(Blocks.OBSIDIAN) || client.world.getBlockState(pos).isOf(Blocks.BEDROCK);
            if (best == null || ready) best = pos;
            if (ready) break;
        }
        if (best == null) return;
        BlockPos up = best.up();
        boolean delayed = ticks % (int) crystalAura.get("Delay") != 0;

        for (EndCrystalEntity c : client.world.getEntitiesByClass(EndCrystalEntity.class, new Box(up), e -> true)) {
            if (delayed) return;
            face(player, c.getBoundingBox().getCenter(), 180);
            client.interactionManager.attackEntity(player, c);
            player.swingHand(Hand.MAIN_HAND);
            return;
        }
        if (!client.world.isAir(up)) return;

        var state = client.world.getBlockState(best);
        if (state.isOf(Blocks.OBSIDIAN) || state.isOf(Blocks.BEDROCK)) {
            if (!delayed) place(client, player, Items.END_CRYSTAL, best, up);
        } else if (state.isAir()) {
            if (!delayed) place(client, player, Items.OBSIDIAN, best.down(), best);
        } else {
            int tool = player.getInventory().getSelectedSlot();
            for (int i = 0; i < 9; i++) {
                if (player.getInventory().getStack(i).getMiningSpeedMultiplier(state)
                        > player.getInventory().getStack(tool).getMiningSpeedMultiplier(state)) tool = i;
            }
            player.getInventory().setSelectedSlot(tool);
            lookTarget = null;
            face(player, Vec3d.ofCenter(best).add(0, 0.49, 0), 180);
            mining = true;
            client.interactionManager.updateBlockBreakingProgress(best, Direction.UP);
            player.swingHand(Hand.MAIN_HAND);
        }
    }

    private void place(MinecraftClient client, ClientPlayerEntity player, net.minecraft.item.Item item, BlockPos support, BlockPos result) {
        for (int i = 0; i < 9; i++) {
            if (!player.getInventory().getStack(i).isOf(item)) continue;
            player.getInventory().setSelectedSlot(i);
            Vec3d top = Vec3d.ofCenter(support).add(0, 0.5, 0);
            face(player, top, 180);
            client.interactionManager.interactBlock(player, Hand.MAIN_HAND, new BlockHitResult(top, Direction.UP, support, false));
            player.swingHand(Hand.MAIN_HAND);
            obsidian = null;
            return;
        }
    }

    private void effects(MinecraftClient client, ClientPlayerEntity player) {
        var particle = switch ((int) esp.get("Effect")) {
            case 1 -> ParticleTypes.FLAME;
            case 2 -> ParticleTypes.SOUL_FIRE_FLAME;
            case 3 -> ParticleTypes.HEART;
            default -> ParticleTypes.END_ROD;
        };
        for (PlayerEntity other : client.world.getPlayers()) {
            if (other == player) continue;
            double angle = ticks * 0.2;
            client.world.addParticleClient(particle, other.getX() + Math.cos(angle) * 0.7, other.getY() + 1,
                    other.getZ() + Math.sin(angle) * 0.7, 0, 0.02, 0);
        }
    }

    private void selfHole(MinecraftClient client, ClientPlayerEntity player) {
        if (holeY == Integer.MIN_VALUE) holeY = player.getBlockPos().getY();
        BlockPos below = player.getBlockPos().down();
        var state = client.world.getBlockState(below);
        boolean done = player.getBlockPos().getY() < holeY && player.isOnGround();
        boolean unsafe = client.world.isAir(below.down()) || state.getHardness(client.world, below) < 0;
        if (done || (unsafe && player.isOnGround())) {
            holeY = Integer.MIN_VALUE;
            toggle(hole);
            return;
        }
        Vec3d speed = player.getVelocity();
        player.setVelocity((below.getX() + 0.5 - player.getX()) * 0.3, speed.y, (below.getZ() + 0.5 - player.getZ()) * 0.3);
        if (!player.isOnGround()) return;
        int tool = player.getInventory().getSelectedSlot();
        for (int i = 0; i < 9; i++) {
            if (player.getInventory().getStack(i).getMiningSpeedMultiplier(state)
                    > player.getInventory().getStack(tool).getMiningSpeedMultiplier(state)) tool = i;
        }
        player.getInventory().setSelectedSlot(tool);
        mining = true;
        client.interactionManager.updateBlockBreakingProgress(below, Direction.UP);
        player.swingHand(Hand.MAIN_HAND);
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("shadowclient.properties");
    }

    static void save() {
        save(file());
    }

    static Path slot(int number) {
        return FabricLoader.getInstance().getConfigDir().resolve("shadowclient-cfg" + number + ".properties");
    }

    static void save(Path path) {
        Properties p = new Properties();
        for (Module m : Module.ALL) {
            p.setProperty(m.name + ".on", String.valueOf(m.on));
            p.setProperty(m.name + ".key", String.valueOf(m.key));
            for (Module.Setting s : m.settings) p.setProperty(m.name + "." + s.name, String.valueOf(s.value));
        }
        try (Writer out = Files.newBufferedWriter(path)) {
            p.store(out, "Shadow Client");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    static boolean load(Path path) {
        if (!Files.exists(path)) return false;
        Properties p = new Properties();
        try (Reader in = Files.newBufferedReader(path)) {
            p.load(in);
            for (Module m : Module.ALL) {
                boolean on = Boolean.parseBoolean(p.getProperty(m.name + ".on", String.valueOf(m.on)));
                if (on != m.on) toggle(m);
                m.key = Integer.parseInt(p.getProperty(m.name + ".key", "-1"));
                for (Module.Setting s : m.settings) {
                    s.value = Float.parseFloat(p.getProperty(m.name + "." + s.name, String.valueOf(s.value)));
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
        return true;
    }
}
