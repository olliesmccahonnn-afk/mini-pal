package com.example.minipal;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

import com.mojang.blaze3d.platform.NativeImage;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.ClientAsset;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;

public final class SkinLoader {
    public static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("minipal/skin.png");
    private static final Identifier ID = Identifier.fromNamespaceAndPath("minipal", "skin");
    private static PlayerSkin skin;

    public static PlayerSkin skin() { return skin; }

    /** Returns a message to show the player. */
    public static String load() {
        try {
            Files.createDirectories(FILE.getParent());
            if (!Files.exists(FILE)) return "Put your skin at " + FILE + " then type /minipal reload";

            NativeImage image;
            try (InputStream in = Files.newInputStream(FILE)) {
                image = NativeImage.read(in);
            }
            if (image.getWidth() != 64 || image.getHeight() != 64) {
                image.close();
                return "The skin must be a 64x64 PNG";
            }

            // Slim (Alex-style) skins leave this arm pixel transparent
            boolean slim = (image.getPixel(54, 20) >>> 24) == 0;

            Minecraft.getInstance().getTextureManager()
                    .register(ID, new DynamicTexture(() -> "minipal skin", image));
            skin = PlayerSkin.insecure(new ClientAsset.ResourceTexture(ID, ID), null, null,
                    slim ? PlayerModelType.SLIM : PlayerModelType.WIDE);
            return "Skin loaded (" + (slim ? "slim" : "wide") + " arms)";
        } catch (IOException e) {
            return "Couldn't read the skin: " + e.getMessage();
        }
    }
}
