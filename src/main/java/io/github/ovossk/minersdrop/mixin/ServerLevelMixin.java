// SPDX-License-Identifier: GPL-3.0-only
package io.github.ovossk.minersdrop.mixin;

import io.github.ovossk.minersdrop.MiningDrops;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerLevel.class)
abstract class ServerLevelMixin {
    @Inject(method = "addFreshEntity", at = @At("HEAD"))
    private void minersDrop$moveMiningDrop(Entity entity, CallbackInfoReturnable<Boolean> callback) {
        if (entity instanceof ItemEntity item) {
            MiningDrops.moveDrop((ServerLevel) (Object) this, item);
        }
    }
}
