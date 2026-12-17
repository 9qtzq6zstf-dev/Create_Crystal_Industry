package com.createcrystalindustry.integration.anvilcraft;

import java.util.function.BiConsumer;

import com.createcrystalindustry.budding.BuddingGrowthEngine;
import com.createcrystalindustry.budding.GrowthDefinition;

import dev.dubhe.anvilcraft.api.block.IBrokenCrystalsBudding;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.jetbrains.annotations.Nullable;

/**
 * 本模组母岩接入铁砧工艺「撼地 · 破坏模式」的公共实现。
 * <p>
 * 撼地对紫水晶母岩的规则是：站在本模组方块上时——若某面邻居是满级晶簇且朝向对着母岩，
 * 就把它拆掉（走撼地自己的掉落与破坏结果）；不管邻居是什么，每次还有 1/4 概率直接
 * 推进一步（不检查概率基数）。本接口把这两步改成调用本模组的生长引擎：
 * <ul>
 *   <li>催熟走 {@link BuddingGrowthEngine#tryGrow}（或珊瑚的 {@link BuddingGrowthEngine#tryGrowCoral}），
 *       光照、环境、水源、流体付费、阶段方块全部沿用母岩自己的生长判定，只把概率基数换成 1
 *       以跳过那一次概率判定（铁砧已经掷过 1/4）；</li>
 *   <li>拆簇只拆本母岩自己的终态晶簇（{@link #clusterBlock()}），且它的朝向必须正对着母岩这一格——
 *       与原版紫水晶母岩只看 {@code minecraft:amethyst_cluster} 且朝向相对母岩一致。</li>
 * </ul>
 * <p>
 * 注意本接口只在 AnvilCraft 已加载时被触及（由 {@code AnvilCraftCompat} 里的兼容子类实现），
 * 所以常驻的方块类不直接实现它。
 * <p>
 * <b>兼容子类必须自己重写下面两个默认方法并调用 {@code AnvilCraftBudding.super}：</b>
 * 本模组母岩的基类都是 {@code BuddingAmethystBlock}，AnvilCraft 的
 * {@code BuddingAmethystBlockMixin} 会把这两个方法的「原版紫水晶」实现注入到父类里；
 * Java 的方法解析里父类的具体方法优先于接口默认方法，子类不显式重写的话，
 * 撼地催熟调的仍是父类那份原版实现（侧面长出紫水晶芽/簇）。
 */
public interface AnvilCraftBudding extends IBrokenCrystalsBudding {

    /** 本母岩当前的生长定义（脚本母岩可被脚本改过，所以每次实时取） */
    GrowthDefinition growthDefinition();

    /** 生长前的付费/条件钩子；没有要求时返回 {@code null} */
    @Nullable
    BuddingGrowthEngine.GrowthGate growthGate();

    /** 本母岩的终态晶簇；珊瑚母岩没有晶簇，返回 {@code null} */
    @Nullable
    Block clusterBlock();

    @Override
    default void anvilcraft$tryGrowBuds(Level level, BlockPos pos, BlockState state) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        BuddingGrowthEngine.tryGrow(serverLevel, pos, level.getRandom(),
                growthDefinition().withChance(1), growthGate());
    }

    @Override
    default void anvilcraft$tryBreakClusters(Level level, BlockPos pos, BlockState state,
                                             BiConsumer<BlockPos, BlockState> breaker) {
        Block cluster = clusterBlock();
        if (cluster == null) {
            return;
        }
        for (Direction side : Direction.values()) {
            BlockPos neighborPos = pos.relative(side);
            BlockState neighborState = level.getBlockState(neighborPos);
            if (neighborState.is(cluster)
                    && neighborState.hasProperty(BlockStateProperties.FACING)
                    && neighborState.getValue(BlockStateProperties.FACING) == side) {
                breaker.accept(neighborPos, neighborState);
            }
        }
    }
}
