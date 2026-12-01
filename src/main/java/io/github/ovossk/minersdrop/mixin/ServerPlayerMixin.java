// SPDX-License-Identifier: GPL-3.0-only
package io.github.ovossk.minersdrop.mixin;

import io.github.ovossk.minersdrop.MiningConfig;
import io.github.ovossk.minersdrop.PlayerDropPreference;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.NameAndId;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerPlayer.class)
abstract class ServerPlayerMixin implements PlayerDropPreference {
    @Unique private static final String minersDrop$preferenceKey = "miners_drop_enabled";
    @Unique private boolean minersDrop$enabled = true;

    @Override
    public boolean minersDrop$isEnabled() {
        return minersDrop$enabled;
    }

    @Override
    public void minersDrop$setEnabled(boolean enabled) {
        minersDrop$enabled = enabled;
    }

    @Inject(method = "<init>", at = @At("RETURN"))
    private void minersDrop$setDefaultPreference(CallbackInfo callback) {
        ServerPlayer player = (ServerPlayer) (Object) this;
        if (player.level().getServer().isSingleplayerOwner(new NameAndId(player.getGameProfile()))) {
            minersDrop$enabled = MiningConfig.get().initialLocalEnabled();
        }
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void minersDrop$loadPreference(ValueInput input, CallbackInfo callback) {
        minersDrop$enabled = input.getBooleanOr(minersDrop$preferenceKey, minersDrop$enabled);
    }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void minersDrop$savePreference(ValueOutput output, CallbackInfo callback) {
        output.putBoolean(minersDrop$preferenceKey, minersDrop$enabled);
    }

    @Inject(method = "restoreFrom", at = @At("TAIL"))
    private void minersDrop$restorePreference(ServerPlayer previous, boolean alive, CallbackInfo callback) {
        minersDrop$enabled = ((PlayerDropPreference) previous).minersDrop$isEnabled();
    }
}
