package com.returncompass.teleport;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.portal.PortalInfo;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.ITeleporter;
import org.jetbrains.annotations.Nullable;

import java.util.function.Function;

public class OverworldTeleporter {
    public static boolean teleportToOverworld(ServerPlayer player) {
        ServerLevel overworld = player.getServer().getLevel(Level.OVERWORLD);
        if (overworld == null) {
            return false;
        }

        BlockPos targetPos = findTargetPos(overworld, player);
        float targetYaw = player.getRespawnDimension() == Level.OVERWORLD
                ? player.getRespawnAngle()
                : overworld.getSharedSpawnAngle();
        float targetPitch = 0.0F;

        final Vec3 targetVec = new Vec3(
                targetPos.getX() + 0.5D,
                targetPos.getY(),
                targetPos.getZ() + 0.5D
        );
        final float yaw = targetYaw;
        final float pitch = targetPitch;

        Entity result = player.changeDimension(overworld, new ITeleporter() {
            @Override
            public PortalInfo getPortalInfo(Entity entity, ServerLevel destWorld,
                                            Function<ServerLevel, PortalInfo> defaultPortalInfo) {
                return new PortalInfo(targetVec, Vec3.ZERO, yaw, pitch);
            }

            @Override
            public Entity placeEntity(Entity entity, ServerLevel currentWorld, ServerLevel destWorld,
                                      float yaw, Function<Boolean, Entity> repositionEntity) {
                Entity moved = repositionEntity.apply(false);
                if (moved == null) {
                    return null;
                }
                // repositionEntity 已通过玩家连接完成同步传送；这里再显式对齐一次坐标，
                // 同时兼容连接实现为空操作的假玩家（如自动化测试、部分模组）
                moved.absMoveTo(targetVec.x, targetVec.y, targetVec.z, yaw, pitch);
                moved.setYHeadRot(yaw);
                moved.setXRot(pitch);
                moved.resetFallDistance();
                moved.setDeltaMovement(Vec3.ZERO);
                return moved;
            }

            @Override
            public boolean playTeleportSound(ServerPlayer player, ServerLevel fromWorld, ServerLevel toWorld) {
                // 使用自定义音效，避免额外的原版传送音效叠加
                return false;
            }
        });

        if (result == null) {
            return false;
        }

        if (result instanceof ServerPlayer serverPlayer) {
            serverPlayer.resetFallDistance();
            serverPlayer.setDeltaMovement(0.0D, 0.0D, 0.0D);
            ServerLevel arrivalLevel = serverPlayer.serverLevel();
            arrivalLevel.playSound(null, serverPlayer.blockPosition(),
                    SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.8F, 1.0F);
            arrivalLevel.sendParticles(ParticleTypes.REVERSE_PORTAL,
                    serverPlayer.getX(), serverPlayer.getY() + 1.0D, serverPlayer.getZ(),
                    32, 0.4D, 0.8D, 0.4D, 0.05D);
        }
        return true;
    }

    private static BlockPos findTargetPos(ServerLevel overworld, ServerPlayer player) {
        BlockPos respawnPos = player.getRespawnPosition();
        if (respawnPos != null
                && player.getRespawnDimension() == Level.OVERWORLD
                && (player.isRespawnForced() || isValidBedRespawn(overworld, respawnPos, player))) {
            BlockPos nearBed = findSafePos(overworld, respawnPos, 12, 6);
            if (nearBed != null) {
                return nearBed;
            }
        }

        BlockPos spawnPos = overworld.getSharedSpawnPos();
        BlockPos nearSpawn = findSafePos(overworld, spawnPos, 24, 16);
        if (nearSpawn != null) {
            return nearSpawn;
        }

        int x = spawnPos.getX();
        int z = spawnPos.getZ();
        int surfaceY = overworld.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        return new BlockPos(x, Math.max(overworld.getMinBuildHeight() + 1, surfaceY), z);
    }

    private static boolean isValidBedRespawn(ServerLevel level, @Nullable BlockPos pos, ServerPlayer player) {
        if (pos == null) {
            return false;
        }
        level.getChunk(pos.getX() >> 4, pos.getZ() >> 4);
        BlockState state = level.getBlockState(pos);
        return state.getBlock() instanceof BedBlock || player.isRespawnForced();
    }

    @Nullable
    private static BlockPos findSafePos(ServerLevel level, BlockPos center, int horizontalRadius, int verticalRange) {
        level.getChunk(center.getX() >> 4, center.getZ() >> 4);
        int minY = Math.max(level.getMinBuildHeight() + 1, center.getY() - verticalRange);
        int maxY = Math.min(level.getMaxBuildHeight() - 2, center.getY() + verticalRange);

        for (int radius = 0; radius <= horizontalRadius; radius++) {
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != radius) {
                        continue;
                    }
                    // 优先在出生点附近上下寻找安全站立位置
                    for (int offset = 0; offset <= maxY - minY; offset++) {
                        int upY = center.getY() + offset;
                        int downY = center.getY() - offset;
                        if (upY <= maxY) {
                            BlockPos candidate = new BlockPos(center.getX() + dx, upY, center.getZ() + dz);
                            if (isSafeStandingPos(level, candidate)) {
                                return candidate;
                            }
                        }
                        if (offset != 0 && downY >= minY) {
                            BlockPos candidate = new BlockPos(center.getX() + dx, downY, center.getZ() + dz);
                            if (isSafeStandingPos(level, candidate)) {
                                return candidate;
                            }
                        }
                    }
                    // 再按地表高度往下查找，适合出生点悬空的情况
                    int topY = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, center.getX() + dx, center.getZ() + dz);
                    for (int y = topY; y >= minY; y--) {
                        BlockPos candidate = new BlockPos(center.getX() + dx, y, center.getZ() + dz);
                        if (isSafeStandingPos(level, candidate)) {
                            return candidate;
                        }
                    }
                }
            }
        }
        return null;
    }

    private static boolean isSafeStandingPos(ServerLevel level, BlockPos pos) {
        BlockPos below = pos.below();
        BlockState floor = level.getBlockState(below);
        BlockState feet = level.getBlockState(pos);
        BlockState head = level.getBlockState(pos.above());

        if (!floor.isFaceSturdy(level, below, Direction.UP)) {
            return false;
        }
        if (floor.is(Blocks.MAGMA_BLOCK) || floor.is(Blocks.CACTUS) || floor.is(Blocks.FIRE)
                || floor.is(Blocks.LAVA) || floor.is(Blocks.SWEET_BERRY_BUSH)
                || floor.is(Blocks.CAMPFIRE) || floor.is(Blocks.SOUL_CAMPFIRE)) {
            return false;
        }
        if (!isPassable(level, pos, feet) || !isPassable(level, pos.above(), head)) {
            return false;
        }
        FluidState fluid = level.getFluidState(pos);
        return fluid.isEmpty();
    }

    private static boolean isPassable(ServerLevel level, BlockPos pos, BlockState state) {
        if (state.is(Blocks.FIRE) || state.is(Blocks.SOUL_FIRE) || state.is(Blocks.NETHER_PORTAL)) {
            return false;
        }
        return state.getCollisionShape(level, pos).isEmpty() && level.getFluidState(pos).isEmpty();
    }
}
