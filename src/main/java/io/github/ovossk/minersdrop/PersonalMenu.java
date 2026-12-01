// SPDX-License-Identifier: GPL-3.0-only
package io.github.ovossk.minersdrop;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import java.util.List;
import java.util.Optional;
import net.minecraft.ChatFormatting;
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
import net.minecraft.server.dialog.Dialog;
import net.minecraft.server.dialog.DialogAction;
import net.minecraft.server.dialog.MultiActionDialog;
import net.minecraft.server.dialog.action.CustomAll;
import net.minecraft.server.dialog.body.PlainMessage;
import net.minecraft.server.level.ServerPlayer;

public final class PersonalMenu {
    public static final String COMMAND = "minersdrop-personal";
    public static final Identifier SAVE_ACTION = Identifier.fromNamespaceAndPath("miners_drop", "personal_settings");
    private static final List<Boolean> SWITCH_VALUES = List.of(false, true);

    private PersonalMenu() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal(COMMAND)
            .requires(source -> source.getPlayer() != null)
            .executes(context -> {
                open(context.getSource().getPlayerOrException());
                return Command.SINGLE_SUCCESS;
            })
            .then(Commands.literal("toggle").executes(context -> {
                ServerPlayer player = context.getSource().getPlayerOrException();
                PlayerDropPreference preference = (PlayerDropPreference) player;
                boolean enabled = !preference.minersDrop$isEnabled();
                preference.minersDrop$setEnabled(enabled);
                player.sendOverlayMessage(enabled ? text("personal_on", "Your drop teleporting is on.")
                    : text("personal_off", "Your drop teleporting is off."));
                return Command.SINGLE_SUCCESS;
            }))
            .then(Commands.literal("set").then(Commands.argument("enabled", BoolArgumentType.bool()).executes(context -> {
                PlayerDropPreference preference = (PlayerDropPreference) context.getSource().getPlayerOrException();
                preference.minersDrop$setEnabled(BoolArgumentType.getBool(context, "enabled"));
                return Command.SINGLE_SUCCESS;
            }))));
    }

    private static void open(ServerPlayer player) {
        boolean enabled = ((PlayerDropPreference) player).minersDrop$isEnabled();
        MiningConfig.Settings settings = MiningConfig.get();
        player.openDialog(Holder.direct(createDialog(enabled, settings.blockDrops(), settings.containerDrops())));
    }

    public static void save(ServerPlayer player, CompoundTag data) {
        if (data.get("enabled") instanceof ByteTag value && (value.value() == 0 || value.value() == 1)) {
            ((PlayerDropPreference) player).minersDrop$setEnabled(value.value() == 1);
            open(player);
        }
    }

    public static boolean isSettingsDialog(Dialog dialog) {
        if (!(dialog instanceof MultiActionDialog menu) || menu.actions().size() != 1
                || !(menu.actions().getFirst().action().orElse(null) instanceof CustomAll action)
                || !SAVE_ACTION.equals(action.id())) {
            return false;
        }
        CompoundTag data = action.additions().orElse(null);
        if (data == null || !(data.get("enabled") instanceof ByteTag next)) {
            return false;
        }
        boolean enabled = next.value() == 0;
        for (boolean blocks : SWITCH_VALUES) {
            for (boolean containers : SWITCH_VALUES) {
                if (menu.equals(createDialog(enabled, blocks, containers))) {
                    return true;
                }
            }
        }
        return false;
    }

    private static MultiActionDialog createDialog(boolean enabled, boolean blockDrops, boolean containerDrops) {
        PlainMessage blocks = locked("blockDrops", "Ordinary block drops", blockDrops);
        PlainMessage containers = locked("containerDrops", "Container drops and contents", containerDrops);
        CommonDialogData data = new CommonDialogData(text("personal_title", "Miner's Drop Personal Settings"),
            Optional.empty(), true, false, DialogAction.CLOSE, List.of(blocks, containers), List.of());

        CompoundTag update = new CompoundTag();
        update.putBoolean("enabled", !enabled);
        Component label = CommonComponents.optionStatus(text("personal_switch", "My drop teleporting"), enabled);
        ActionButton toggle = new ActionButton(new CommonButtonData(label, 240),
            Optional.of(new CustomAll(SAVE_ACTION, Optional.of(update))));
        ActionButton done = new ActionButton(new CommonButtonData(CommonComponents.GUI_DONE, 120), Optional.empty());
        return new MultiActionDialog(data, List.of(toggle), Optional.of(done), 1);
    }

    private static PlainMessage locked(String key, String fallback, boolean enabled) {
        return new PlainMessage(CommonComponents.optionStatus(text(key, fallback), enabled).withStyle(ChatFormatting.GRAY), 240);
    }

    private static Component text(String key, String fallback) {
        return Component.translatableWithFallback("miners_drop.config." + key, fallback);
    }
}
