// SPDX-License-Identifier: GPL-3.0-only
package io.github.ovossk.minersdrop.mixin;

import io.github.ovossk.minersdrop.AdminMenu;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.common.ServerboundCustomClickActionPacket;
import net.minecraft.server.network.ServerCommonPacketListenerImpl;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerCommonPacketListenerImpl.class)
abstract class ServerCommonPacketListenerMixin {
    @Inject(method = "handleCustomClickAction", at = @At(value = "INVOKE", target =
        "Lnet/minecraft/server/MinecraftServer;handleCustomClickAction(Lnet/minecraft/resources/Identifier;Ljava/util/Optional;)V"),
        cancellable = true)
    private void minersDrop$saveMenu(ServerboundCustomClickActionPacket packet, CallbackInfo callback) {
        if (!AdminMenu.SAVE_ACTION.equals(packet.id())) {
            return;
        }
        if ((Object) this instanceof ServerGamePacketListenerImpl listener
                && packet.payload().orElse(null) instanceof CompoundTag data) {
            AdminMenu.save(listener.getPlayer(), data);
        }
        callback.cancel();
    }
}
