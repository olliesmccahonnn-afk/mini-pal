package com.example.minipal;

import java.util.ArrayDeque;
import java.util.Deque;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.ClientMannequin;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** A client-only mannequin: the server never knows it exists. */
public class MiniPal extends ClientMannequin {
    private MiniChicken chicken;

    // Where the player has walked, so the pal goes round corners instead of through them
    private final Deque<Vec3> trail = new ArrayDeque<>();

    public enum Taunt {
        TEABAG("Get rekt", 40), SPIN("Wheeee!", 40), HOP("Too slow!", 40), PUNCH("Fight me!", 40),
        SWORD("En garde!", 70), BOW("Don't move...", 60), ARMOR("Suit up!", 100), PET("Good chicken", 80);

        final String line;
        final int ticks;
        Taunt(String line, int ticks) { this.line = line; this.ticks = ticks; }
    }

    private Taunt taunt;
    private int tauntAge;
    private Vec3 tauntSpot;

    public MiniPal(Level level) {
        super(level, Minecraft.getInstance().playerSkinRenderCache());
        setId(-424242); // negative, so it can't clash with a server entity
        noPhysics = true;
        setNoGravity(true);
    }

    public void setSize(double scale) {
        getAttribute(Attributes.SCALE).setBaseValue(scale);
        if (chicken != null) chicken.getAttribute(Attributes.SCALE).setBaseValue(scale * 1.1);
    }

    public void taunt(Taunt next) {
        if (taunt != null) stopTaunt();
        taunt = next;
        tauntAge = 0;
        tauntSpot = position();
        String line = Config.current.lines.getOrDefault(next.name().toLowerCase(java.util.Locale.ROOT), next.line);
        setCustomName(Component.literal(line));
        setCustomNameVisible(Config.current.showSpeech);
        if (next == Taunt.PET) spawnChicken();
    }

    private void stopTaunt() {
        taunt = null;
        setPos(tauntSpot.x, tauntSpot.y, tauntSpot.z);
        setPose(Pose.STANDING);
        setCustomName(null);
        setCustomNameVisible(false);
        removeChicken();
        // Put everything away
        setLivingEntityFlag(1, false);
        for (EquipmentSlot slot : EquipmentSlot.values()) setItemSlot(slot, ItemStack.EMPTY);
    }

    private void spawnChicken() {
        if (!(level() instanceof ClientLevel world)) return;
        // Just in front of the pal, scaled with it
        double scale = getAttributeValue(Attributes.SCALE);
        Vec3 spot = position().add(Vec3.directionFromRotation(0, getYRot()).scale(scale * 1.2));
        chicken = new MiniChicken(world);
        chicken.getAttribute(Attributes.SCALE).setBaseValue(scale * 1.1);
        chicken.snapTo(spot.x, spot.y, spot.z, getYRot() + 90, 0); // side on
        chicken.setYBodyRot(getYRot() + 90);
        chicken.setYHeadRot(getYRot() + 90);
        world.addEntity(chicken);
    }

    private void removeChicken() {
        if (chicken != null) chicken.discard();
        chicken = null;
    }

    @Override
    public void remove(Entity.RemovalReason reason) {
        removeChicken();
        super.remove(reason);
    }

    private void performTaunt(LocalPlayer player) {
        // Face the player while taunting
        Vec3 look = player.position().subtract(tauntSpot);
        float yaw = (float) Math.toDegrees(Math.atan2(-look.x, look.z));
        double lift = 0;

        // Keep facing the chicken rather than the player
        if (taunt == Taunt.PET && chicken != null) {
            look = chicken.position().subtract(tauntSpot);
            yaw = (float) Math.toDegrees(Math.atan2(-look.x, look.z));
        }

        switch (taunt) {
            case TEABAG -> setPose(tauntAge / 4 % 2 == 0 ? Pose.CROUCHING : Pose.STANDING);
            case SPIN -> yaw += tauntAge * 36;
            case HOP -> lift = Math.abs(Math.sin(tauntAge * Math.PI / 10)) * 0.5;
            case PUNCH -> { if (tauntAge % 8 == 0) swing(InteractionHand.MAIN_HAND); }
            case PET -> {
                setPose(Pose.CROUCHING);
                if (tauntAge % 12 == 0) swing(InteractionHand.MAIN_HAND);
                if (tauntAge % 20 == 10 && chicken != null) {
                    level().addParticle(ParticleTypes.HEART, chicken.getX(),
                            chicken.getY() + chicken.getBbHeight() + 0.1, chicken.getZ(), 0, 0, 0);
                }
            }
            case SWORD -> {
                // Bend down to pick it up, then swing it
                if (tauntAge == 0) setPose(Pose.CROUCHING);
                if (tauntAge == 12) {
                    setPose(Pose.STANDING);
                    setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(item(Config.current.sword)));
                }
                if (tauntAge > 20 && tauntAge % 8 == 0) swing(InteractionHand.MAIN_HAND);
            }
            case BOW -> {
                // Pull out a bow and aim it at you
                if (tauntAge == 0) setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
                if (tauntAge == 10) setLivingEntityFlag(1, true); // start drawing
                if (tauntAge == 50) setLivingEntityFlag(1, false); // let go
            }
            case ARMOR -> {
                // One piece at a time, feet first
                if (tauntAge == 5) wear(EquipmentSlot.FEET, "boots");
                if (tauntAge == 20) wear(EquipmentSlot.LEGS, "leggings");
                if (tauntAge == 35) wear(EquipmentSlot.CHEST, "chestplate");
                if (tauntAge == 50) wear(EquipmentSlot.HEAD, "helmet");
            }
        }

        setPos(tauntSpot.x, tauntSpot.y + lift, tauntSpot.z);
        setYRot(yaw);
        setYBodyRot(yaw);
        setYHeadRot(yaw);

        if (++tauntAge >= taunt.ticks) stopTaunt();
    }

    private void wear(EquipmentSlot slot, String piece) {
        setItemSlot(slot, new ItemStack(item("minecraft:" + Config.current.armor + "_" + piece)));
    }

    // An unknown or mistyped id just gives an empty hand or slot
    private static net.minecraft.world.item.Item item(String id) {
        Identifier parsed = Identifier.tryParse(String.valueOf(id));
        return parsed == null ? Items.AIR : BuiltInRegistries.ITEM.getValue(parsed);
    }

    // Hides the "NPC" label mannequins show under their name
    @Override
    public Component belowNameDisplay() { return null; }

    @Override
    public PlayerSkin getSkin() {
        PlayerSkin custom = SkinLoader.skin();
        return custom != null ? custom : super.getSkin();
    }

    @Override
    public void tick() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null) {
            // Give up the taunt if the player walks off
            if (taunt != null && tauntSpot.distanceTo(player.position()) > Math.max(6, Config.current.followDistance + 3)) stopTaunt();
            if (taunt != null) performTaunt(player);
            else follow(player);
        }
        super.tick();
        updateSwingTime();
        super.calculateEntityAnimation(false); // swings the arms and legs
    }

    private void follow(LocalPlayer player) {
        Vec3 target = player.position();

        if (position().distanceTo(target) > Config.current.teleportDistance) {
            trail.clear();
            snapTo(target.x, target.y, target.z, player.getYRot(), 0);
            return;
        }

        if (trail.isEmpty() || trail.peekLast().distanceTo(target) > 0.2) trail.addLast(target);
        while (trail.size() > 200) trail.removeFirst();

        Vec3 pos = position();
        double gap = pos.distanceTo(target);
        // Go faster the further behind it is
        double budget = Math.min(Math.max(0, gap - Config.current.followDistance),
                (0.15 + gap * 0.08) * Config.current.followSpeed);
        Vec3 next = pos;

        while (budget > 0 && !trail.isEmpty()) {
            Vec3 point = trail.peekFirst();
            double d = next.distanceTo(point);
            if (d <= budget) {
                next = point;
                budget -= d;
                trail.removeFirst();
            } else {
                next = next.add(point.subtract(next).scale(budget / d));
                budget = 0;
            }
        }

        Vec3 moved = next.subtract(pos);
        Vec3 look = moved.horizontalDistanceSqr() > 0.0004 ? moved : target.subtract(pos);
        float yaw = (float) Math.toDegrees(Math.atan2(-look.x, look.z));

        setPos(next.x, next.y, next.z);
        setYRot(yaw);
        setYBodyRot(yaw);
        setYHeadRot(yaw);
    }

    // We animate once in tick(), so ignore the game's own calls
    @Override
    public void calculateEntityAnimation(boolean includeHeight) {}

    // Never get in the player's way
    @Override
    public boolean isPickable() { return false; }

    @Override
    public boolean isPushable() { return false; }

    @Override
    protected void doPush(Entity other) {}

    @Override
    protected void pushEntities() {}
}
