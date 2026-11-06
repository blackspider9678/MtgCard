package com.spider.mtgcard.client.compat;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.texture.TextureResources;

import java.util.function.Supplier;

/** Uploads an owned image and releases its native memory, including on failure. */
public final class DynamicTextures {
    public static TextureResources upload(Supplier<String> label, NativeImage image) {
        try (image) {
            // Unlike the old DynamicTexture, TextureResources does not own the image.
            return TextureResources.from2dImage(label, image);
        }
    }

    private DynamicTextures() {}
}
