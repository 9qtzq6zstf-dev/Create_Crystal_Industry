package com.createcrystalindustry.mixin.compat.cybergoggles;

import java.util.List;
import java.util.Set;

import net.neoforged.fml.loading.LoadingModList;

import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/**
 * 赛博护目镜（create_cyber_goggles）可选兼容层的开关。
 * <p>
 * 这份配置里的 mixin 会实现 CCG 的 {@code OutlineRenderable} 并调用它的线框 API；玩家没装 CCG 时
 * 这类引用会 NoClassDefFoundError，所以要在 Mixin 应用前按模组是否安装整条跳过。
 * 和 CCG 自己的 {@code CCGMixinPlugin} 一样用 {@link LoadingModList} 判定。
 */
public final class CyberGogglesMixinPlugin implements IMixinConfigPlugin {

    private static final String CYBER_GOGGLES_MOD_ID = "create_cyber_goggles";

    @Override
    public void onLoad(String mixinPackage) {
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        LoadingModList modList = LoadingModList.get();
        return modList != null && modList.getModFileById(CYBER_GOGGLES_MOD_ID) != null;
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
    }

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }
}
