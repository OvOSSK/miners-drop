// SPDX-License-Identifier: GPL-3.0-only
package io.github.ovossk.minersdrop.client;

import io.github.ovossk.minersdrop.MiningConfig;
import java.io.IOException;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import org.slf4j.LoggerFactory;

final class MiningConfigScreen extends Screen {
    private final Screen parent;
    private final MiningConfig.Settings initialSettings;
    private boolean enabled;
    private boolean blockDrops;
    private boolean containerDrops;
    private boolean remote;
    private String errorKey;
    private CycleButton<Boolean> blocksButton;
    private CycleButton<Boolean> containersButton;

    MiningConfigScreen(Screen parent) {
        super(text("title"));
        this.parent = parent;
        initialSettings = MiningConfig.get();
        enabled = initialSettings.enabled();
        blockDrops = initialSettings.blockDrops();
        containerDrops = initialSettings.containerDrops();
    }

    @Override
    protected void init() {
        int x = (width - 240) / 2;
        int y = height / 2 - 52;
        ClientPacketListener connection = minecraft.getConnection();
        remote = connection != null && minecraft.getSingleplayerServer() == null;
        if (remote) {
            if (connection.getCommands().getRoot().getChild("minersdrop") != null) {
                addRenderableWidget(Button.builder(text("open_server"), button -> {
                    minecraft.gui.setScreen(null);
                    connection.sendCommand("minersdrop");
                }).bounds(x, y + 32, 240, 20).build());
            }
            addRenderableWidget(Button.builder(CommonComponents.GUI_BACK, button -> onClose())
                .bounds(x + 60, y + 62, 120, 20).build());
            return;
        }

        addRenderableWidget(CycleButton.onOffBuilder(enabled).create(x, y, 240, 20, text("enabled"), (button, value) -> {
            enabled = value;
            updateActiveOptions();
        }));
        blocksButton = addRenderableWidget(CycleButton.onOffBuilder(blockDrops)
            .create(x, y + 24, 240, 20, text("blockDrops"), (button, value) -> blockDrops = value));
        containersButton = addRenderableWidget(CycleButton.onOffBuilder(containerDrops)
            .create(x, y + 48, 240, 20, text("containerDrops"), (button, value) -> containerDrops = value));
        updateActiveOptions();

        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> save())
            .bounds(x, y + 80, 117, 20).build());
        addRenderableWidget(Button.builder(CommonComponents.GUI_CANCEL, button -> onClose())
            .bounds(x + 123, y + 80, 117, 20).build());
    }

    private void updateActiveOptions() {
        blocksButton.active = enabled;
        containersButton.active = enabled;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        super.extractRenderState(graphics, mouseX, mouseY, delta);
        graphics.centeredText(font, title, width / 2, height / 2 - 76, 0xFFFFFFFF);
        if (remote) {
            graphics.centeredText(font, text("remote"), width / 2, height / 2 - 44, 0xFFBBBBBB);
        } else if (errorKey != null) {
            graphics.centeredText(font, text(errorKey), width / 2, height / 2 + 54, 0xFFFF6868);
        }
    }

    private void save() {
        try {
            if (MiningConfig.saveIfUnchanged(initialSettings, new MiningConfig.Settings(enabled, blockDrops, containerDrops))) {
                onClose();
            } else {
                errorKey = "local_stale";
            }
        } catch (IOException failure) {
            LoggerFactory.getLogger("miners_drop").warn("Could not save singleplayer settings", failure);
            errorKey = "save_error";
        }
    }

    @Override
    public void onClose() {
        minecraft.gui.setScreen(parent);
    }

    private static Component text(String key) {
        return Component.translatable("miners_drop.config." + key);
    }
}
