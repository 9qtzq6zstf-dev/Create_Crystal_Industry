package com.createcrystalindustry.particle;

import net.minecraft.core.particles.SimpleParticleType;

/**
 * 「冰封／灼寒」身边飘的那点霜花。
 * <p>
 * 这颗粒子存在的唯一理由是<b>把效果自带粒子被写死的初速抹掉</b>：原版
 * {@code LivingEntity#tickEffects} 往实体身上撒效果粒子时，速度那三个参数恒为 {@code (1,1,1)}，
 * 而 {@code SnowflakeParticle} 恰好拿它当初始速度（{@code this.xd = xSpeed + random}），
 * 于是霜花从玩家身上斜着甩出去——这就是那颗「白色粒子朝 +x、+z 抛射」的 bug。
 * <p>
 * 换成自己的类型之后，客户端那半（{@code client/particle/FrostFlakeParticles}）就能把速度按 0
 * 转交给原版同一个 {@code SnowflakeParticle.Provider}：外观一模一样，只是不再飞。
 * 为什么不学「灼寒」父类那样直接用原版类型的理由见 {@code FrozenEffect#createParticleOptions}。
 * <p>
 * 不带数据，所以直接继承 {@link SimpleParticleType}——原版那个构造函数是 {@code protected}，
 * 只能靠继承拿到（同 {@link FlameFlowParticleType} 是带数据类型的情形，两者对照着看）。
 */
public class FrostFlakeParticleType extends SimpleParticleType {

    public FrostFlakeParticleType() {
        // 不绕过原版的粒子数量上限：效果粒子是常规表现，不该享有「爆炸」那种无视上限的特权
        super(false);
    }
}
