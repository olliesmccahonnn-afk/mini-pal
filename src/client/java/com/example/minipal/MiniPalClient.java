package com.example.minipal;

import java.util.concurrent.ThreadLocalRandom;

import com.mojang.brigadier.arguments.DoubleArgumentType;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.argument;
import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal;

public class MiniPalClient implements ClientModInitializer {
    private MiniPal pal;
    private boolean enabled = true;

    private int nextTaunt = 600;

    @Override
    public void onInitializeClient() {
        ClientLifecycleEvents.CLIENT_STARTED.register(client -> {
            Config.load();
            SkinLoader.load();
        });
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) -> dispatcher.register(
                literal("minipal")
                        .then(literal("reload").executes(ctx -> {
                            ctx.getSource().sendFeedback(Component.literal(Config.load()));
                            ctx.getSource().sendFeedback(Component.literal(SkinLoader.load()));
                            if (pal != null) pal.setSize(Config.current.size);
                            nextTaunt = Config.current.tauntMinSeconds * 20;
                            return 1;
                        }))
                        .then(literal("toggle").executes(ctx -> {
                            enabled = !enabled;
                            ctx.getSource().sendFeedback(Component.literal("Mini Pal " + (enabled ? "on" : "off")));
                            return 1;
                        }))
                        .then(literal("taunt")
                                .executes(ctx -> { randomTaunt(); return 1; })
                                .then(literal("teabag").executes(ctx -> doTaunt(MiniPal.Taunt.TEABAG)))
                                .then(literal("spin").executes(ctx -> doTaunt(MiniPal.Taunt.SPIN)))
                                .then(literal("hop").executes(ctx -> doTaunt(MiniPal.Taunt.HOP)))
                                .then(literal("punch").executes(ctx -> doTaunt(MiniPal.Taunt.PUNCH)))
                                .then(literal("sword").executes(ctx -> doTaunt(MiniPal.Taunt.SWORD)))
                                .then(literal("bow").executes(ctx -> doTaunt(MiniPal.Taunt.BOW)))
                                .then(literal("armor").executes(ctx -> doTaunt(MiniPal.Taunt.ARMOR)))
                                .then(literal("pet").executes(ctx -> doTaunt(MiniPal.Taunt.PET))))
                        .then(literal("autotaunt").executes(ctx -> {
                            Config.current.autoTaunts = !Config.current.autoTaunts;
                            Config.save();
                            ctx.getSource().sendFeedback(Component.literal("Random taunts " + (Config.current.autoTaunts ? "on" : "off")));
                            return 1;
                        }))
                        .then(literal("size").then(argument("scale", DoubleArgumentType.doubleArg(0.1, 2))
                                .executes(ctx -> {
                                    double size = DoubleArgumentType.getDouble(ctx, "scale");
                                    Config.current.size = size;
                                    Config.save();
                                    if (pal != null) pal.setSize(size);
                                    return 1;
                                })))));
    }

    private int doTaunt(MiniPal.Taunt taunt) {
        if (pal != null) pal.taunt(taunt);
        return 1;
    }

    private void randomTaunt() {
        MiniPal.Taunt[] all = MiniPal.Taunt.values();
        doTaunt(all[ThreadLocalRandom.current().nextInt(all.length)]);
    }

    private void tick(Minecraft client) {
        if (client.level == null || client.player == null) {
            pal = null;
            return;
        }
        if (!enabled) {
            if (pal != null) pal.remove(Entity.RemovalReason.DISCARDED);
            pal = null;
            return;
        }
        // Respawn after changing dimension, dying, or unloading
        if (pal == null || pal.isRemoved() || pal.level() != client.level) {
            pal = new MiniPal(client.level);
            pal.setSize(Config.current.size);
            pal.snapTo(client.player.getX(), client.player.getY(), client.player.getZ(), client.player.getYRot(), 0);
            client.level.addEntity(pal);
        }
        // A random taunt every so often
        if (Config.current.autoTaunts && !client.isPaused() && --nextTaunt <= 0) {
            randomTaunt();
            nextTaunt = ThreadLocalRandom.current().nextInt(Config.current.tauntMinSeconds * 20,
                    Config.current.tauntMaxSeconds * 20 + 1);
        }
    }
}
