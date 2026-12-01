// SPDX-License-Identifier: GPL-3.0-only
package io.github.ovossk.minersdrop;

public interface PlayerDropPreference {
    boolean minersDrop$isEnabled();

    void minersDrop$setEnabled(boolean enabled);
}
