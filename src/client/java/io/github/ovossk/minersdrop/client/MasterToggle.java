// SPDX-License-Identifier: GPL-3.0-only
package io.github.ovossk.minersdrop.client;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.ovossk.minersdrop.MiningConfig;
import java.io.IOException;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.slf4j.LoggerFactory;

public final class MasterToggle {
    public static final KeyMapping KEY = new KeyMapping(
        "key.miners_drop.toggle", InputConstants.UNKNOWN.getValue(),
        KeyMapping.Category.register(Identifier.fromNamespaceAndPath("miners_drop", "controls"))
    );
    private static boolean wasDown;

    private MasterToggle() {
    }

    public static void tick(Minecraft client) {
        boolean clicked = KEY.consumeClick();
        while (KEY.consumeClick()) {
            // Drain keyboard repeats and handle only the beginning of a press.
        }

        boolean pressed = clicked && !wasDown;
        wasDown = KEY.isDown();
        if (!pressed || KEY.isUnbound() || client.gui.screen() != null || client.gui.overlay() != null
                || client.player == null || client.getSingleplayerServer() == null) {
            return;
        }

        try {
            boolean enabled = MiningConfig.toggleEnabled();
            client.player.sendOverlayMessage(Component.translatable(
                enabled ? "miners_drop.key.enabled" : "miners_drop.key.disabled"
            ));
        } catch (IOException failure) {
            LoggerFactory.getLogger("miners_drop").warn("Could not save master switch", failure);
            client.player.sendOverlayMessage(Component.translatable("miners_drop.config.save_error"));
        }
    }
}
