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
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.dialog.ActionButton;
import net.minecraft.server.dialog.CommonButtonData;
import net.minecraft.server.dialog.CommonDialogData;
import net.minecraft.server.dialog.Dialog;
import net.minecraft.server.dialog.DialogAction;
import net.minecraft.server.dialog.MultiActionDialog;
import net.minecraft.server.dialog.action.CustomAll;
import net.minecraft.server.dialog.body.DialogBody;
import net.minecraft.server.dialog.body.PlainMessage;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;
import org.slf4j.LoggerFactory;

public final class AdminMenu {
    public static final Identifier SAVE_ACTION = Identifier.fromNamespaceAndPath("miners_drop", "save_settings");
    private static final long MENU_LIFETIME = TimeUnit.MINUTES.toNanos(5);
    private static final List<Boolean> SWITCH_VALUES = List.of(false, true);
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
        player.openDialog(Holder.direct(createDialog(settings, session.token())));
    }

    private static MultiActionDialog createDialog(MiningConfig.Settings settings, String token) {
        return createDialog(settings, token, false);
    }

    private static MultiActionDialog createDialog(MiningConfig.Settings settings, String token, boolean legacy) {
        Component blocks = label("blockDrops", "Ordinary block drops", settings.blockDrops());
        Component containers = label("containerDrops", "Container drops and contents", settings.containerDrops());
        ActionButton blockButton = toggle(token, "blockDrops", blocks);
        ActionButton containerButton = toggle(token, "containerDrops", containers);
        List<ActionButton> actions = List.of(blockButton, containerButton);
        List<DialogBody> body = List.of();
        if (legacy) {
            boolean enabled = settings.initialLocalEnabled();
            ActionButton master = toggle(token, "enabled", label("enabled", "Master switch", enabled));
            actions = enabled ? List.of(master, blockButton, containerButton) : List.of(master);
            if (!enabled) {
                body = List.of(locked(blocks), locked(containers));
            }
        }
        CommonDialogData data = new CommonDialogData(
            Component.translatableWithFallback("miners_drop.config.server_title", "Miner's Drop Server Settings"),
            Optional.empty(), true, false, DialogAction.CLOSE, body, List.of()
        );
        ActionButton done = new ActionButton(new CommonButtonData(CommonComponents.GUI_DONE, 120), Optional.empty());
        return new MultiActionDialog(data, actions, Optional.of(done), 1);
    }

    public static boolean isSettingsDialog(Dialog dialog) {
        if (!(dialog instanceof MultiActionDialog menu)) {
            return false;
        }
        int actionCount = menu.actions().size();
        if (actionCount < 1 || actionCount > 3) {
            return false;
        }
        if (!(menu.actions().getFirst().action().orElse(null) instanceof CustomAll action)
                || !SAVE_ACTION.equals(action.id())) {
            return false;
        }
        String token = action.additions().map(data -> data.getStringOr("token", "")).orElse("");
        if (token.length() != 36) {
            return false;
        }

        // Match the entire layout and its actions before changing how the client presents it.
        boolean legacy = actionCount != 2;
        boolean enabled = actionCount == 3;
        for (boolean blocks : SWITCH_VALUES) {
            for (boolean containers : SWITCH_VALUES) {
                if (menu.equals(createDialog(new MiningConfig.Settings(enabled, blocks, containers), token, legacy))) {
                    return true;
                }
            }
        }
        return false;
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
            MiningConfig.Settings updated = toggleSetting(session.settings(), data.getStringOr("setting", ""));
            if (MiningConfig.saveIfUnchanged(session.settings(), updated)) {
                open(player);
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

    private static Component label(String key, String fallback, boolean enabled) {
        return CommonComponents.optionStatus(Component.translatableWithFallback("miners_drop.config." + key, fallback), enabled);
    }

    private static PlainMessage locked(Component label) {
        return new PlainMessage(label.copy().withStyle(ChatFormatting.GRAY), 240);
    }

    private static ActionButton toggle(String token, String setting, Component label) {
        CompoundTag data = new CompoundTag();
        data.putString("token", token);
        data.putString("setting", setting);
        return new ActionButton(new CommonButtonData(label, 240),
            Optional.of(new CustomAll(SAVE_ACTION, Optional.of(data))));
    }

    private static MiningConfig.Settings toggleSetting(MiningConfig.Settings current, String setting) {
        return switch (setting) {
            case "blockDrops" -> new MiningConfig.Settings(current.initialLocalEnabled(), !current.blockDrops(), current.containerDrops());
            case "containerDrops" -> new MiningConfig.Settings(current.initialLocalEnabled(), current.blockDrops(), !current.containerDrops());
            default -> throw new IllegalArgumentException("Unknown setting " + setting);
        };
    }

    private static void tell(ServerPlayer player, String key, String fallback) {
        player.sendSystemMessage(Component.translatableWithFallback("miners_drop.config." + key, fallback));
    }

    private record Session(String token, MiningConfig.Settings settings, long openedAt) {
    }
}
