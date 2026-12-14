package com.createcrystalindustry.duck;

/**
 * 方块实体身上「玩家给它戴的是我们的夜视仪护目镜」这个标记。
 * <p>
 * Create 的护目镜彩蛋只有一个 {@code boolean goggles}，戴的是哪种护目镜它不记；这里在它旁边再混一份状态，
 * 渲染时才能在同一个分支点换成我们自己的模型（Create 自己的护目镜外观不受影响）。
 * <p>
 * 实现方：{@code FrogportBlockEntityMixin}（蛙港）、{@code ArmBlockEntityMixin}（动力臂）。
 * <p>
 * 注意：这类「鸭脖接口」必须放在 mixin 包之外。mixin 包（{@code com.createcrystalindustry.mixin}）里的类
 * 不允许被包外的类直接引用，而合并后的目标类会 {@code implements} 本接口，等于目标类直接引用了它，
 * 放在 mixin 包里会在目标类加载时抛 {@code IllegalClassLoadError}。
 */
public interface NightVisionGogglesHolder {

    /** 与 Create 的 {@code "Goggles"} 并列的 NBT 键，存进同一个 compound。 */
    String NBT_KEY = "YunxianNVGoggles";

    boolean yunxian$isNightVisionGoggles();

    void yunxian$setNightVisionGoggles(boolean value);
}
