// SPDX-License-Identifier: GPL-3.0-only
package io.github.ovossk.minersdrop;

import java.util.function.BooleanSupplier;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.Vec3;

public final class MiningDrops {
    private static final ThreadLocal<BreakContext> ACTIVE_BREAK = new ThreadLocal<>();

    private MiningDrops() {
    }

    public static boolean duringBreak(ServerPlayer player, BlockPos position, BooleanSupplier breakBlock) {
        BreakContext previous = ACTIVE_BREAK.get();
        BreakContext current = contextFor(player, position);
        if (current == null && previous == null) {
            return breakBlock.getAsBoolean();
        }

        ACTIVE_BREAK.set(current);
        try {
            return breakBlock.getAsBoolean();
        } finally {
            if (previous == null) {
                ACTIVE_BREAK.remove();
            } else {
                ACTIVE_BREAK.set(previous);
            }
        }
    }

    private static BreakContext contextFor(ServerPlayer player, BlockPos position) {
        if (!((PlayerDropPreference) player).minersDrop$isEnabled()) {
            return null;
        }

        MiningConfig.Settings settings = MiningConfig.get();
        ServerLevel level = player.level();
        boolean container = level.getBlockEntity(position) instanceof Container;
        boolean move = container ? settings.containerDrops() : settings.blockDrops();
        return move ? new BreakContext(player, level, position.immutable()) : null;
    }

    public static void moveDrop(ServerLevel level, ItemEntity item) {
        BreakContext context = ACTIVE_BREAK.get();
        if (context == null || context.level() != level || context.player().level() != level) {
            return;
        }

        // Vanilla may place a drop just outside the broken block to avoid collision.
        if (context.position().distChessboard(item.blockPosition()) > 1) {
            return;
        }

        item.setPos(context.player().position());
        item.setDeltaMovement(Vec3.ZERO);
    }

    private record BreakContext(ServerPlayer player, ServerLevel level, BlockPos position) {
    }
}
