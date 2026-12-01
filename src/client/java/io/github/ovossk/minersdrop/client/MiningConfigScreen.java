// SPDX-License-Identifier: GPL-3.0-only
package io.github.ovossk.minersdrop.client;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.ovossk.minersdrop.MiningConfig;
import java.io.IOException;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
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
    private InputConstants.Key shortcut = InputConstants.getKey(MasterToggle.KEY.saveString());
    private Button shortcutButton;
    private boolean bindingShortcut;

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
        int y = height / 2 - 66;
        ClientPacketListener connection = minecraft.getConnection();
        remote = connection != null && minecraft.getSingleplayerServer() == null;
        if (remote) {
            addShortcutButton(x, y + 30);
            if (connection.getCommands().getRoot().getChild("minersdrop") != null) {
                addRenderableWidget(Button.builder(text("open_server"), button -> {
                    minecraft.gui.setScreen(null);
                    connection.sendCommand("minersdrop");
                }).bounds(x, y + 54, 240, 20).build());
            }
            addFooter(x, y + 84);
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
        addShortcutButton(x, y + 72);
        addFooter(x, y + 104);
    }

    private void addFooter(int x, int y) {
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> save())
            .bounds(x, y, 117, 20).build());
        addRenderableWidget(Button.builder(CommonComponents.GUI_CANCEL, button -> onClose())
            .bounds(x + 123, y, 117, 20).build());
    }

    private void addShortcutButton(int x, int y) {
        shortcutButton = addRenderableWidget(Button.builder(shortcutLabel(), button -> {
            bindingShortcut = true;
            button.setMessage(shortcutLabel());
        }).bounds(x, y, 240, 20).build());
    }

    private Component shortcutLabel() {
        return bindingShortcut ? text("key_capture")
            : Component.translatable("miners_drop.config.key", shortcut.getDisplayName());
    }

    private void bindShortcut(InputConstants.Key key) {
        shortcut = key;
        bindingShortcut = false;
        shortcutButton.setMessage(shortcutLabel());
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (!bindingShortcut) {
            return super.keyPressed(event);
        }
        bindShortcut(event.key() == InputConstants.KEY_ESCAPE ? InputConstants.UNKNOWN : InputConstants.getKey(event));
        return true;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (!bindingShortcut) {
            return super.mouseClicked(event, doubleClick);
        }
        bindShortcut(InputConstants.Type.MOUSE.getOrCreate(event.button()));
        return true;
    }

    private void updateActiveOptions() {
        blocksButton.active = enabled;
        containersButton.active = enabled;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        super.extractRenderState(graphics, mouseX, mouseY, delta);
        graphics.centeredText(font, title, width / 2, height / 2 - 88, 0xFFFFFFFF);
        if (remote) {
            graphics.centeredText(font, text("remote"), width / 2, height / 2 - 60, 0xFFBBBBBB);
        } else if (errorKey != null) {
            graphics.centeredText(font, text(errorKey), width / 2, height / 2 + 64, 0xFFFF6868);
        }
    }

    private void save() {
        try {
            if (!remote && !MiningConfig.saveIfUnchanged(initialSettings,
                    new MiningConfig.Settings(enabled, blockDrops, containerDrops))) {
                errorKey = "local_stale";
                return;
            }
            if (!MasterToggle.KEY.saveString().equals(shortcut.getName())) {
                MasterToggle.KEY.setKey(shortcut);
                KeyMapping.resetMapping();
                minecraft.options.save();
            }
            onClose();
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
