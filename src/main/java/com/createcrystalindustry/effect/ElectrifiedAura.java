package com.createcrystalindustry.effect;

import com.createcrystalindustry.registry.ModEffects;
import com.createcrystalindustry.util.ShockImmunityHelper;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/**
 * 「感电」的施加规则：生物待在**弧光石系列方块**（母岩 + 三级芽 + 晶簇）或**电流浆**附近即获得，
 * 离开约 3 秒后自然消退（效果本身做什么见 {@link ElectrifiedZap}）。
 * <p>
 * <b>现在不生效</b>：弧光石那条链还是半成品（{@code BuddingFamilies.isHidden}），玩家在正常游戏里
 * 拿不到弧光石，也就没人带得上感电。注册处（{@code Yunxian} 的构造器）据此没挂 {@link #onEntityTick}，
 * 让这套实体侧判定先不空转；家族做完、把 isHidden 里的判断删掉，注册处会跟着一起挂回来。
 * <p>
 * 判定放在<b>实体 tick 侧</b>而不是方块侧：方块没有每 tick 的钩子（随机刻太稀疏，撑不起"待着就有"的手感），
 * 而生物数量有限、扫描半径又小，代价可控。三处细节都是为了便宜：
 * <ul>
 *   <li>按实体错开（{@code tickCount + id}），每个生物每 {@link #CHECK_INTERVAL} tick 才扫一次；</li>
 *   <li>先按 16³ 分区过一遍调色板（{@link ArclightSource#maybeHasSource}）：周围 8 个分区里
 *       一个场方块都没有就整段跳过，<b>一次方块都不读</b>。刷怪塔、动物圈、野外这些
 *       「根本不在场里」的绝大多数生物，开销就只剩这一下；</li>
 *   <li>真进了场才逐格找，并且由内向外一圈圈扩：站在晶体旁边时头一层就命中，不扫满 7³。
 *       判定本身仍交给 {@link ArclightSource#isSource}，与客户端冒火花的判定共用同一份逻辑。</li>
 * </ul>
 * <p>
 * <b>全套 {@code shock_immune} 盔甲的生物完全不获得</b>（判定见 {@link ShockImmunityHelper}），
 * 已经带在身上的也会被摘掉。判定这一份就够：{@link ArclightSource#isSource} 涵盖母岩 + 三级芽 +
 * 晶簇 + 电流浆，所以免疫不必改判定源，在这里拦一道即可。
 */
public final class ElectrifiedAura {

    /** 判定半径（格），以生物所在格为中心扫 (2R+1)³ 的立方体 */
    private static final int RADIUS = 3;

    /** 每个生物每隔这么多 tick 检查一次（按实体错开，不是所有生物挤在同一 tick） */
    private static final int CHECK_INTERVAL = 10;

    /** 每次施加的时长：比检查间隔长得多，所以"待着不走"时效果不会一闪一闪 */
    private static final int DURATION = 60;

    private ElectrifiedAura() {
    }

    public static void onEntityTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof LivingEntity living)) {
            return;
        }
        if (!(living.level() instanceof ServerLevel level)) {
            return; // 只在服务端施加
        }
        if ((living.tickCount + living.getId()) % CHECK_INTERVAL != 0) {
            return;
        }
        if (ShockImmunityHelper.isWearingFullSet(living)) {
            // 全套 shock_immune 盔甲：既然不该获得，身上已有的也顺手摘掉——
            // 否则穿着甲走进场时残留的那几秒会让人觉得"免疫没生效"。
            // 放在间歇闸门之后：那 10 tick 的延迟无所谓，而这个判定不必每 tick 白跑。
            if (living.hasEffect(ModEffects.ELECTRIFIED)) {
                living.removeEffect(ModEffects.ELECTRIFIED);
            }
            return;
        }
        if (nearSource(level, living.blockPosition())) {
            // ambient=true 让粒子更淡；visible=true 才有粒子提示
            living.addEffect(new MobEffectInstance(ModEffects.ELECTRIFIED, DURATION, 0, true, true));
        }
    }

    private static boolean nearSource(ServerLevel level, BlockPos center) {
        if (!anySectionMaybeHasSource(level, center)) {
            return false; // 周围这 8 个分区里一个场方块都没有：一次 getBlockState 都不用做
        }
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        // 由内向外一圈一圈扩：站在晶体旁边时第 r=1 层（27 格）就命中，不必把 7³ 扫满
        for (int r = 0; r <= RADIUS; r++) {
            for (int dy = -r; dy <= r; dy++) {
                for (int dz = -r; dz <= r; dz++) {
                    for (int dx = -r; dx <= r; dx++) {
                        // 只取刚好在这一层壳上的偏移：内层上一轮已经扫过，别重复读方块
                        if (Math.max(Math.abs(dx), Math.max(Math.abs(dy), Math.abs(dz))) != r) {
                            continue;
                        }
                        if (ArclightSource.isSource(level, cursor.setWithOffset(center, dx, dy, dz))) {
                            return true;
                        }
                    }
                }
            }
        }
        return false;
    }

    /**
     * 7³ 的方块盒子最多横跨 2×2×2 个 16³ 分区；<b>只要没有哪个分区「可能含场方块」就直接结束</b>。
     * <p>
     * 判定本身只查分区调色板、不读方块（见 {@link ArclightSource#maybeHasSource}），所以代价从
     * 「每个生物 343 次 {@code getBlockState}」降到「最多 4 次区块查找 + 8 次调色板查询」。
     * 这条捷径只在 {@code false} 时生效——它给的是确定结论，不是近似。
     */
    private static boolean anySectionMaybeHasSource(ServerLevel level, BlockPos center) {
        int minY = center.getY() - RADIUS;
        int maxY = center.getY() + RADIUS;

        // 换成区块里的分区下标，并把探出世界高度的部分裁掉：那截没有方块，旧写法读到的也只是 VOID_AIR
        int sectionsCount = level.getSectionsCount();
        int firstSection = level.getSectionIndex(minY);
        int lastSection = level.getSectionIndex(maxY);
        if (lastSection < 0 || firstSection >= sectionsCount) {
            return false;
        }
        firstSection = Math.max(firstSection, 0);
        lastSection = Math.min(lastSection, sectionsCount - 1);

        int minX = center.getX() - RADIUS;
        int maxX = center.getX() + RADIUS;
        int minZ = center.getZ() - RADIUS;
        int maxZ = center.getZ() + RADIUS;
        for (int chunkX = minX >> 4; chunkX <= maxX >> 4; chunkX++) {
            for (int chunkZ = minZ >> 4; chunkZ <= maxZ >> 4; chunkZ++) {
                LevelChunk chunk = level.getChunk(chunkX, chunkZ);
                for (int index = firstSection; index <= lastSection; index++) {
                    if (ArclightSource.maybeHasSource(chunk.getSections()[index])) {
                        return true;
                    }
                }
            }
        }
        return false;
    }
}
