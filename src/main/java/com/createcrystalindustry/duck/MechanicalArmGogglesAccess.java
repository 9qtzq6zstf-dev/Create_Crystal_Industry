package com.createcrystalindustry.duck;

/**
 * 读动力臂上 Create 那把护目镜的安装状态：{@code ArmBlockEntity.goggles} 是包可见字段，包外拿不到，
 * 由 {@code ArmBlockEntityMixin} 把它转成一个方法。
 * <p>
 * 用途：右键动力臂时只有「还没有护目镜」的那一次才是真装上，其余情况 Create 的 lambda 会直接
 * {@code PASS_TO_DEFAULT_BLOCK_INTERACTION}，不能顺手把夜视仪标记也点亮。
 * <p>
 * 放在 mixin 包之外的原因见 {@link NightVisionGogglesHolder}。
 */
public interface MechanicalArmGogglesAccess {

    boolean yunxian$hasCreateGoggles();
}
