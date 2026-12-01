// SPDX-License-Identifier: GPL-3.0-only
package io.github.ovossk.minersdrop;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.concurrent.TimeUnit;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.Holder;
import net.minecraft.nbt.ByteTag;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.dialog.ActionButton;
import net.minecraft.server.dialog.CommonButtonData;
import net.minecraft.server.dialog.CommonDialogData;
import net.minecraft.server.dialog.ConfirmationDialog;
import net.minecraft.server.dialog.DialogAction;
import net.minecraft.server.dialog.Input;
import net.minecraft.server.dialog.action.CustomAll;
import net.minecraft.server.dialog.input.BooleanInput;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;
import org.slf4j.LoggerFactory;

public final class AdminMenu {
    public static final Identifier SAVE_ACTION = Identifier.fromNamespaceAndPath("miners_drop", "save_settings");
    private static final long MENU_LIFETIME = TimeUnit.MINUTES.toNanos(5);
    // Accessed by command and packet handlers on the server thread.
    private static final Map<ServerPlayer, Session> OPEN_MENUS = new WeakHashMap<>();

    private AdminMenu() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("minersdrop")
            .requires(source -> source.permissions().hasPermission(Permissions.COMMANDS_ADMIN))
            .executes(context -> {
                open(context.getSource().getPlayerOrException());
                return Command.SINGLE_SUCCESS;
            }));
    }

    private static void open(ServerPlayer player) {
        MiningConfig.Settings settings = MiningConfig.get();
        Session session = new Session(UUID.randomUUID().toString(), settings, System.nanoTime());
        OPEN_MENUS.put(player, session);

        CommonDialogData data = new CommonDialogData(
            Component.translatableWithFallback("miners_drop.config.server_title", "Miner's Drop Server Settings"),
            Optional.empty(), true, false, DialogAction.CLOSE, List.of(), List.of(
                toggle("enabled", "Enabled", settings.enabled()),
                toggle("blockDrops", "Ordinary block drops", settings.blockDrops()),
                toggle("containerDrops", "Container drops and contents", settings.containerDrops())
            )
        );
        CompoundTag token = new CompoundTag();
        token.putString("token", session.token());
        ActionButton save = new ActionButton(new CommonButtonData(CommonComponents.GUI_DONE, 120),
            Optional.of(new CustomAll(SAVE_ACTION, Optional.of(token))));
        ActionButton cancel = new ActionButton(new CommonButtonData(CommonComponents.GUI_CANCEL, 120), Optional.empty());
        player.openDialog(Holder.direct(new ConfirmationDialog(data, save, cancel)));
    }

    public static void save(ServerPlayer player, CompoundTag data) {
        if (!player.permissions().hasPermission(Permissions.COMMANDS_ADMIN)) {
            return;
        }

        Session session = OPEN_MENUS.get(player);
        if (session == null || !session.token().equals(data.getStringOr("token", ""))) {
            return;
        }
        OPEN_MENUS.remove(player);

        if (System.nanoTime() - session.openedAt() >= MENU_LIFETIME) {
            tell(player, "expired", "The settings menu expired. Open /minersdrop again.");
            return;
        }

        try {
            MiningConfig.Settings updated = new MiningConfig.Settings(
                readToggle(data, "enabled"), readToggle(data, "blockDrops"), readToggle(data, "containerDrops")
            );
            if (MiningConfig.saveIfUnchanged(session.settings(), updated)) {
                tell(player, "saved", "Miner's Drop settings saved.");
            } else {
                tell(player, "stale", "Settings changed while this menu was open. Open /minersdrop again.");
            }
        } catch (IllegalArgumentException failure) {
            tell(player, "invalid", "Invalid settings. Open /minersdrop again.");
        } catch (IOException failure) {
            LoggerFactory.getLogger("miners_drop").warn("Could not save server settings", failure);
            tell(player, "save_error", "Could not save the settings. See the game log.");
        }
    }

    private static Input toggle(String key, String fallback, boolean initial) {
        Component label = Component.translatableWithFallback("miners_drop.config." + key, fallback);
        return new Input(key, new BooleanInput(label, initial, "true", "false"));
    }

    private static boolean readToggle(CompoundTag data, String key) {
        if (data.get(key) instanceof ByteTag value && (value.value() == 0 || value.value() == 1)) {
            return value.value() == 1;
        }
        throw new IllegalArgumentException("Invalid boolean for " + key);
    }

    private static void tell(ServerPlayer player, String key, String fallback) {
        player.sendSystemMessage(Component.translatableWithFallback("miners_drop.config." + key, fallback));
    }

    private record Session(String token, MiningConfig.Settings settings, long openedAt) {
    }
}
