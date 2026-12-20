package com.brocreeper;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.phys.AABB;

public final class CreeperSpawner {
    private CreeperSpawner() {}

    public static void spawnAround(ServerPlayer player, int count) {
        ServerLevel level = player.serverLevel();
        for (int i = 0; i < count; i++) {
            BlockPos pos = findSpot(level, player, level.random);
            EntityType.CREEPER.spawn(level, pos, MobSpawnType.EVENT);
        }
    }

    private static BlockPos findSpot(ServerLevel level, ServerPlayer player, RandomSource r) {
        BlockPos base = player.blockPosition();
        for (int attempt = 0; attempt < 16; attempt++) {
            double ang = r.nextDouble() * Math.PI * 2;
            double dist = 2.5 + r.nextDouble() * 2.0;
            int x = base.getX() + (int) Math.round(Math.cos(ang) * dist);
            int z = base.getZ() + (int) Math.round(Math.sin(ang) * dist);
            for (int dy = 2; dy >= -2; dy--) {
                BlockPos pos = new BlockPos(x, base.getY() + dy, z);
                BlockPos below = pos.below();
                AABB box = new AABB(x + 0.2, pos.getY(), z + 0.2, x + 0.8, pos.getY() + 1.7, z + 0.8);
                if (level.getBlockState(below).isFaceSturdy(level, below, Direction.UP)
                        && level.getBlockState(pos).getFluidState().isEmpty()
                        && level.noCollision(box)) {
                    return pos;
                }
            }
        }
        return base; // si no hay sitio libre, justo encima del jugador
    }
}
