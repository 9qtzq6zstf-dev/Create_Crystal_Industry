package com.createcrystalindustry.worldgen;

import com.createcrystalindustry.budding.BuddingFamilies;
import com.createcrystalindustry.budding.BuddingFamilies.RegisteredFamily;
import com.createcrystalindustry.config.ModConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * 珊瑚礁里「把一块珊瑚换成同色珊瑚母岩」的那一步，三种珊瑚形状（树 / 爪 / 菇）共用。
 * <p>
 * 思路与荧石母岩相同：母岩不是另找地方摆，而是<b>替换</b>自然生成物的一部分。原版的珊瑚礁由
 * {@code minecraft:warm_ocean_vegetation} 里内联的珊瑚树 / 珊瑚爪 / 珊瑚菇三种特征生成，本模组把那个
 * 配置整体换成 {@link CoralTreeBuddingFeature} 等三个子类（数据文件
 * {@code data/minecraft/worldgen/configured_feature/warm_ocean_vegetation.json}），于是珊瑚礁刚长好时
 * 就能决定要不要留一块当母岩。
 * <p>
 * 珊瑚特征挑一种珊瑚块铺满整棵礁石（同一次生成只用一种颜色），所以这里按「这块礁石用的是哪种珊瑚块」
 * 反查家族，再把整棵礁石<b>最底下</b>的那一格换成对应的母岩——与荧石母岩替换荧石团最底部同一刀法。
 * <p>
 * 扫描范围限制在原点所在区块内：世界生成期间读取相邻区块可能触发还在生成中的区块，是区块生成死循环的
 * 常见来源；珊瑚礁的基础部分本来就落在原点附近，够用。
 */
final class CoralBuddingReplacer {

    /** 以特征原点为中心的水平搜索半径（再按区块边界夹一次） */
    private static final int HORIZONTAL_RADIUS = 8;
    /** 珊瑚菇会往下沉几格，礁石底部可能低于原点 */
    private static final int DOWN_REACH = 4;
    /** 珊瑚树最高 3 格、分枝再往上一段，留够余量 */
    private static final int UP_REACH = 14;

    private CoralBuddingReplacer() {
    }

    /**
     * 掷概率，命中就把这块礁石最底下的一格换成同色母岩。
     *
     * @param level  正在生成的世界
     * @param random 该特征的随机源
     * @param origin 特征原点
     * @param coral  本次生成用的珊瑚块状态（{@code BlockTags.CORAL_BLOCKS} 里随机挑中的那一种）
     */
    static void tryReplace(LevelAccessor level, RandomSource random, BlockPos origin, BlockState coral) {
        // 先掷概率再扫方块：绝大多数珊瑚礁不用扫，世界生成的开销只有一次随机数
        if (random.nextFloat() >= ModConfig.Common.CORAL_BUDDING_CHANCE.get()) {
            return;
        }
        RegisteredFamily family = familyOf(coral);
        if (family == null || !ModConfig.Common.enabled(family.spec().id())) {
            return;
        }
        BlockPos lowest = lowestCoral(level, origin, coral);
        if (lowest == null) {
            return;
        }
        // 和其余世界生成特征一样用 flags 2：生成中的区块不需要邻居更新
        level.setBlock(lowest, family.budding().get().defaultBlockState(), 2);
    }

    /** 珊瑚块 → 家族：家族的掉落物就是同色的 {@code minecraft:<颜色>_coral_block} */
    @Nullable
    private static RegisteredFamily familyOf(BlockState coral) {
        for (RegisteredFamily family : BuddingFamilies.ALL) {
            if (family.spec().coral() != null
                    && family.spec().buddingDrop().get().asItem() == coral.getBlock().asItem()) {
                return family;
            }
        }
        return null;
    }

    /**
     * 原点附近、同一区块内最低的一格珊瑚块。从下往上扫，找到就返回，所以拿到的一定是最底下那块。
     */
    @Nullable
    private static BlockPos lowestCoral(LevelAccessor level, BlockPos origin, BlockState coral) {
        ChunkPos chunk = new ChunkPos(origin.getX() >> 4, origin.getZ() >> 4);
        int minX = Math.max(origin.getX() - HORIZONTAL_RADIUS, chunk.getMinBlockX());
        int maxX = Math.min(origin.getX() + HORIZONTAL_RADIUS, chunk.getMaxBlockX());
        int minZ = Math.max(origin.getZ() - HORIZONTAL_RADIUS, chunk.getMinBlockZ());
        int maxZ = Math.min(origin.getZ() + HORIZONTAL_RADIUS, chunk.getMaxBlockZ());
        int minY = Math.max(level.getMinBuildHeight(), origin.getY() - DOWN_REACH);
        int maxY = Math.min(level.getMaxBuildHeight() - 1, origin.getY() + UP_REACH);

        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int y = minY; y <= maxY; y++) {
            for (int x = minX; x <= maxX; x++) {
                for (int z = minZ; z <= maxZ; z++) {
                    if (level.getBlockState(cursor.set(x, y, z)).is(coral.getBlock())) {
                        return cursor.immutable();
                    }
                }
            }
        }
        return null;
    }
}
