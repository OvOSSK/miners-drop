// SPDX-License-Identifier: GPL-3.0-only
package io.github.ovossk.minersdrop.client.mixin;

import io.github.ovossk.minersdrop.client.MasterToggle;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
abstract class MinecraftMixin {
    @Inject(method = "tick", at = @At("TAIL"))
    private void minersDrop$checkMasterToggle(CallbackInfo callback) {
        MasterToggle.tick((Minecraft) (Object) this);
    }
}
