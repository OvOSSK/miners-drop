// SPDX-License-Identifier: GPL-3.0-only
package io.github.ovossk.minersdrop.client.mixin;

import io.github.ovossk.minersdrop.AdminMenu;
import io.github.ovossk.minersdrop.PersonalMenu;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.layouts.LayoutElement;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.dialog.DialogScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.server.dialog.Dialog;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(DialogScreen.class)
abstract class DialogScreenMixin extends Screen {
    @Shadow @Final private Dialog dialog;
    @Shadow private Button warningButton;
    @Unique private boolean minersDrop$settingsDialog;

    protected DialogScreenMixin(Component title) {
        super(title);
    }

    @Inject(method = "createTitleWithWarningButton", at = @At("HEAD"), cancellable = true)
    private void minersDrop$showSettingsTitle(CallbackInfoReturnable<LayoutElement> callback) {
        minersDrop$settingsDialog = AdminMenu.isSettingsDialog(dialog) || PersonalMenu.isSettingsDialog(dialog);
        if (minersDrop$settingsDialog) {
            callback.setReturnValue(new StringWidget(getTitle(), getFont()));
        }
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void minersDrop$removeSettingsWarning(CallbackInfo callback) {
        // Vanilla registers the warning separately from the header layout.
        if (minersDrop$settingsDialog) {
            removeWidget(warningButton);
        }
    }
}
