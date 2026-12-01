// SPDX-License-Identifier: GPL-3.0-only
package io.github.ovossk.minersdrop.client;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.ovossk.minersdrop.PersonalMenu;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.resources.Identifier;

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
                || client.player == null) {
            return;
        }
        ClientPacketListener connection = client.getConnection();
        if (connection != null && connection.getCommands().getRoot().getChild(PersonalMenu.COMMAND) != null) {
            connection.sendCommand(PersonalMenu.COMMAND + " toggle");
        }
    }
}
