// SPDX-License-Identifier: GPL-3.0-only
package io.github.ovossk.minersdrop;

import net.fabricmc.api.ModInitializer;

public final class MinersDrop implements ModInitializer {
    @Override
    public void onInitialize() {
        MiningConfig.load();
    }
}
