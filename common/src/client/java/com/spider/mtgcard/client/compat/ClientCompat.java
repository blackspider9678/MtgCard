package com.spider.mtgcard.client.compat;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

public final class ClientCompat {
    /** Convert Minecraft's mouse button ids to the legacy GLFW-style ids used by our manual GUIs. */
    public static int legacyMouseButton(MouseButtonEvent click) {
        return switch (click.button()) {
            case InputConstants.MOUSE_BUTTON_RIGHT -> 1;
            case InputConstants.MOUSE_BUTTON_MIDDLE -> 2;
            default -> click.button() - 1;
        };
    }

    public static boolean isKeyDown(int key) {
        return InputConstants.isKeyDown(key);
    }

    public static InputConstants.Type keyboardType() {
        return InputConstants.Type.KEYBOARD;
    }

    public static RenderType itemGlint(Identifier texture) {
        return RenderTypes.itemCutoutGlint(texture);
    }

    private ClientCompat() {}
}
