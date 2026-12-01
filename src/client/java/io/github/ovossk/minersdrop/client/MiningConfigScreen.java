// SPDX-License-Identifier: GPL-3.0-only
package io.github.ovossk.minersdrop.client;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.ovossk.minersdrop.MiningConfig;
import io.github.ovossk.minersdrop.PersonalMenu;
import io.github.ovossk.minersdrop.PlayerDropPreference;
import java.io.IOException;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.server.IntegratedServer;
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
    private boolean localWorld;
    private boolean personalRequested;
    private boolean personalLoaded;
    private boolean previousPersonalEnabled;
    private String errorKey;
    private CycleButton<Boolean> masterButton;
    private CycleButton<Boolean> blocksButton;
    private CycleButton<Boolean> containersButton;
    private InputConstants.Key shortcut = InputConstants.getKey(MasterToggle.KEY.saveString());
    private Button shortcutButton;
    private boolean bindingShortcut;

    MiningConfigScreen(Screen parent) {
        super(text("title"));
        this.parent = parent;
        initialSettings = MiningConfig.get();
        enabled = initialSettings.initialLocalEnabled();
        blockDrops = initialSettings.blockDrops();
        containerDrops = initialSettings.containerDrops();
    }

    @Override
    protected void init() {
        int x = (width - 240) / 2;
        int y = height / 2 - 66;
        ClientPacketListener connection = minecraft.getConnection();
        IntegratedServer server = minecraft.getSingleplayerServer();
        remote = connection != null && server == null;
        localWorld = server != null && minecraft.player != null;
        if (remote) {
            addShortcutButton(x, y + 30);
            int menuY = y + 54;
            if (addRemoteMenuButton(connection, PersonalMenu.COMMAND, "open_personal", x, menuY)) {
                menuY += 24;
            }
            if (addRemoteMenuButton(connection, "minersdrop", "open_server", x, menuY)) {
                menuY += 24;
            }
            addFooter(x, menuY + 6);
            return;
        }

        masterButton = addRenderableWidget(CycleButton.onOffBuilder(enabled)
            .create(x, y, 240, 20, text(localWorld ? "enabled" : "initial_local_enabled"), (button, value) -> {
            enabled = value;
            updateActiveOptions();
        }));
        masterButton.active = !localWorld || personalLoaded;
        blocksButton = addRenderableWidget(CycleButton.onOffBuilder(blockDrops)
            .create(x, y + 24, 240, 20, text("blockDrops"), (button, value) -> blockDrops = value));
        containersButton = addRenderableWidget(CycleButton.onOffBuilder(containerDrops)
            .create(x, y + 48, 240, 20, text("containerDrops"), (button, value) -> containerDrops = value));
        updateActiveOptions();
        if (localWorld && !personalRequested) {
            loadPersonalSwitch(server);
        }
        addShortcutButton(x, y + 72);
        addFooter(x, y + 104);
    }

    private boolean addRemoteMenuButton(ClientPacketListener connection, String command, String label, int x, int y) {
        if (connection.getCommands().getRoot().getChild(command) == null) {
            return false;
        }
        addRenderableWidget(Button.builder(text(label), button -> {
            minecraft.gui.setScreen(null);
            connection.sendCommand(command);
        }).bounds(x, y, 240, 20).build());
        return true;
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
        boolean canEditFeatures = (!localWorld || personalLoaded) && enabled;
        blocksButton.active = canEditFeatures;
        containersButton.active = canEditFeatures;
    }

    private void loadPersonalSwitch(IntegratedServer server) {
        personalRequested = true;
        Minecraft client = minecraft;
        var playerId = client.player.getUUID();
        server.submit(() -> {
            var player = server.getPlayerList().getPlayer(playerId);
            return player == null ? initialSettings.initialLocalEnabled()
                : ((PlayerDropPreference) player).minersDrop$isEnabled();
        }).thenAccept(value -> client.execute(() -> {
            previousPersonalEnabled = value;
            enabled = value;
            personalLoaded = true;
            masterButton.setValue(value);
            masterButton.active = true;
            updateActiveOptions();
        }));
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
            boolean initialLocalEnabled = localWorld ? initialSettings.initialLocalEnabled() : enabled;
            if (!remote && !MiningConfig.saveIfUnchanged(initialSettings,
                    new MiningConfig.Settings(initialLocalEnabled, blockDrops, containerDrops))) {
                errorKey = "local_stale";
                return;
            }
            if (!MasterToggle.KEY.saveString().equals(shortcut.getName())) {
                MasterToggle.KEY.setKey(shortcut);
                KeyMapping.resetMapping();
                minecraft.options.save();
            }
            if (localWorld && personalLoaded && enabled != previousPersonalEnabled) {
                ClientPacketListener connection = minecraft.getConnection();
                if (connection != null) {
                    connection.sendCommand(PersonalMenu.COMMAND + " set " + enabled);
                }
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
