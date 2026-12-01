// SPDX-License-Identifier: GPL-3.0-only
package io.github.ovossk.minersdrop.client;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;

public final class MinersDropModMenu implements ModMenuApi {
    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return MiningConfigScreen::new;
    }
}
