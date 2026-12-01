// SPDX-License-Identifier: GPL-3.0-only
package io.github.ovossk.minersdrop.mixin;

import io.github.ovossk.minersdrop.AdminMenu;
import io.github.ovossk.minersdrop.PersonalMenu;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.Commands;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Commands.class)
abstract class CommandsMixin {
    @Inject(method = "<init>", at = @At("RETURN"))
    private void minersDrop$registerMenu(Commands.CommandSelection selection, CommandBuildContext context, CallbackInfo callback) {
        var dispatcher = ((Commands) (Object) this).getDispatcher();
        AdminMenu.register(dispatcher);
        PersonalMenu.register(dispatcher);
    }
}
