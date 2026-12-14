package com.createcrystalindustry.client.budding;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.createcrystalindustry.Yunxian;
import com.createcrystalindustry.budding.BuddingFamilies;
import com.mojang.blaze3d.platform.NativeImage;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.Unit;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;

/**
 * 珊瑚母岩叠加层的颜色：从底图（珊瑚块贴图）现算最暗的纹理颜色，不写死任何颜色。
 * <p>
 * 1.21.1 没有 TextureStitchEvent，也没有 BlockTintSource：贴图在每次资源重载时
 * 用 {@link PreparableReloadListener} 直接读原始 PNG（不依赖图集，也就不会读到大图集的空白边），
 * 染色走 {@link RegisterColorHandlersEvent.Block} + {@code BlockColor}。
 * <p>
 * 只对「没有芽/簇阶段」的家族（珊瑚母岩）生效：它们的底图就是自己掉落物的那张方块贴图，
 * 例如 {@code minecraft:block/tube_coral_block}。失活的珊瑚母岩用同一套叠加层，
 * 底图是原版的失活珊瑚块（{@code minecraft:block/dead_tube_coral_block}）。
 */
@EventBusSubscriber(modid = Yunxian.MODID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class CoralOverlayTint {

    private static final Logger LOGGER = LoggerFactory.getLogger("create_crystal_industry/coral_overlay_tint");
    private static final String LISTENER_NAME = "create_crystal_industry:coral_overlay_tint";
    /** 参与计算的像素 alpha 门槛：半透明以下的像素当背景丢掉 */
    private static final int ALPHA_THRESHOLD = 128;
    private static final int WHITE = 0xFFFFFFFF;

    /** 方块 → ARGB。每次资源重载整表替换，渲染线程只读，不需要锁 */
    private static volatile Map<Block, Integer> colors = Map.of();

    private CoralOverlayTint() {
    }

    /** 一块要染色的方块与它自己的底图（活母岩：原版珊瑚块；失活母岩：原版失活珊瑚块） */
    private record TintedBlock(Block block, ResourceLocation texture) {
    }

    /**
     * 参与染色的方块清单：每块珊瑚母岩 + 它的失活形态。
     * 方块在注册完成后才能 {@code get()}，所以这里每次现取（只在客户端初始化与资源重载时调用）。
     */
    private static List<TintedBlock> tintedBlocks() {
        List<TintedBlock> tinted = new ArrayList<>();
        for (BuddingFamilies.RegisteredFamily family : BuddingFamilies.ALL) {
            // 只处理真的注册了、并且没有芽/簇阶段的家族（即珊瑚母岩）
            if (!family.isRegistered() || family.hasStages()) {
                continue;
            }
            tinted.add(new TintedBlock(family.budding().get(), baseTextureOf(family)));
            if (family.deadBudding() != null) {
                Block dead = family.deadBudding().get();
                tinted.add(new TintedBlock(dead,
                        ResourceLocation.withDefaultNamespace("block/dead_" + family.spec().id() + "_block")));
            }
        }
        return tinted;
    }

    // ==================== 注册 ====================

    @SubscribeEvent
    public static void onRegisterReloadListeners(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener(new TintReloadListener());
    }

    @SubscribeEvent
    public static void onRegisterBlockColors(RegisterColorHandlersEvent.Block event) {
        for (TintedBlock tinted : tintedBlocks()) {
            Block block = tinted.block();
            event.register((state, level, pos, tintIndex) -> tintOf(block), block);
        }
    }

    /**
     * 物品形态（物品栏 / 手持 / 展示框 / 掉落物）用的是物品模型，走的是 {@code ItemColor} 而不是
     * {@code BlockColor}；不注册这条的话叠加层就没有颜色，看起来就是一张原始 general.png 盖在方块上。
     */
    @SubscribeEvent
    public static void onRegisterItemColors(RegisterColorHandlersEvent.Item event) {
        for (TintedBlock tinted : tintedBlocks()) {
            Block block = tinted.block();
            event.register((stack, tintIndex) -> tintOf(block), block.asItem());
        }
    }

    /** 取缓存色；还没算出来（或图读不到）时退回白色，等价于不染色 */
    private static int tintOf(Block block) {
        Integer cached = colors.get(block);
        return cached != null ? cached : WHITE;
    }

    // ==================== 重载时算颜色 ====================

    private static final class TintReloadListener implements PreparableReloadListener {

        @Override
        public CompletableFuture<Void> reload(PreparationBarrier barrier, ResourceManager resources,
                                              ProfilerFiller prepareProfiler, ProfilerFiller reloadProfiler,
                                              Executor background, Executor game) {
            // 读图放在准备阶段：只有 10 张小图，直接同步读即可
            Map<Block, Integer> computed = new HashMap<>();
            for (TintedBlock tinted : tintedBlocks()) {
                Integer color = darkestColor(resources, tinted.texture());
                if (color != null) {
                    computed.put(tinted.block(), color);
                }
            }
            // 等其它监听器准备完，再在主线程整体换表
            return barrier.wait(Unit.INSTANCE)
                    .thenRunAsync(() -> colors = Map.copyOf(computed), game);
        }

        @Override
        public String getName() {
            return LISTENER_NAME;
        }
    }

    /**
     * 底图路径：珊瑚母岩的掉落物就是珊瑚块，它的注册名直接就是贴图路径
     * （{@code minecraft:tube_coral_block} → {@code minecraft:block/tube_coral_block}）。
     */
    private static ResourceLocation baseTextureOf(BuddingFamilies.RegisteredFamily family) {
        ItemLike drop = family.spec().buddingDrop().get();
        if (drop.asItem() instanceof BlockItem item) {
            ResourceLocation id = BuiltInRegistries.BLOCK.getKey(item.getBlock());
            return ResourceLocation.fromNamespaceAndPath(id.getNamespace(), "block/" + id.getPath());
        }
        // 兜底：按家族 id 拼原版珊瑚块路径
        return ResourceLocation.fromNamespaceAndPath("minecraft", "block/" + family.spec().id() + "_block");
    }

    /**
     * 读 PNG → 寻找感知亮度最暗的不透明像素 → 0xFFRRGGBB。
     * <p>
     * {@link NativeImage} 内存里按 R、G、B、A 顺序逐字节存放，{@code getPixelRGBA} 在小端机器上
     * 读出来的 int 是 <b>A&lt;&lt;24 | B&lt;&lt;16 | G&lt;&lt;8 | R</b>，所以取分量要按位取，
     * 不能当成 {@code 0xAARRGGBB} 直接用。
     */
    private static Integer darkestColor(ResourceManager resources, ResourceLocation texture) {
        ResourceLocation png = texture.withPrefix("textures/").withSuffix(".png");
        Optional<Resource> resource = resources.getResource(png);
        if (resource.isEmpty()) {
            LOGGER.warn("珊瑚叠加层取色失败：找不到贴图 {}", png);
            return null;
        }

        double minLuminance = Double.MAX_VALUE;
        int darkestR = 0;
        int darkestG = 0;
        int darkestB = 0;
        int count = 0;

        try (InputStream stream = resource.get().open();
             NativeImage image = NativeImage.read(stream)) {
            for (int y = 0; y < image.getHeight(); y++) {
                for (int x = 0; x < image.getWidth(); x++) {
                    int pixel = image.getPixelRGBA(x, y);
                    int alpha = (pixel >>> 24) & 0xFF;
                    if (alpha <= ALPHA_THRESHOLD) {
                        continue;
                    }

                    int r = pixel & 0xFF;
                    int g = (pixel >>> 8) & 0xFF;
                    int b = (pixel >>> 16) & 0xFF;

                    // 使用 Rec. 601 标准计算感知亮度
                    double luminance = 0.299 * r + 0.587 * g + 0.114 * b;

                    if (luminance < minLuminance) {
                        minLuminance = luminance;
                        darkestR = r;
                        darkestG = g;
                        darkestB = b;
                    }
                    count++;
                }
            }
        } catch (IOException | RuntimeException e) {
            LOGGER.warn("珊瑚叠加层取色失败：{}", png, e);
            return null;
        }

        if (count == 0) {
            LOGGER.warn("珊瑚叠加层取色失败：{} 没有不透明像素", png);
            return null;
        }

        return 0xFF000000 | (darkestR << 16) | (darkestG << 8) | darkestB;
    }
}
