package com.createcrystalindustry.client.particle;

import com.createcrystalindustry.Yunxian;
import com.createcrystalindustry.registry.ModParticles;

import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SnowflakeParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.SimpleParticleType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;

/**
 * 给 {@code frost_flake} 挂上客户端那半：粒子本身不自己画，整颗交给原版 {@link SnowflakeParticle.Provider}，
 * 只有一处不一样——<b>传进来的速度按 0 转下去</b>。
 * <p>
 * 为什么非得换这一手：原版 {@code LivingEntity#tickEffects} 撒效果粒子时，速度是写死的
 * {@code (1.0, 1.0, 1.0)}；而 {@link SnowflakeParticle} 的构造函数把这个数直接当初始速度
 * （{@code this.xd = xSpeed + (random*2-1)*0.05}），加上重力 0.225、水平阻力 0.95，
 * 就变成从玩家身上先朝 +x/+y/+z 冲一段、再往下掉的抛物线——正是「白色粒子往 +x、+z 抛射」那颗 bug。
 * 换成 0 之后才是原版自己播雪花时的用法（那里传的就是 0）：原地冒出来，慢慢往下飘。
 * <p>
 * 走 {@code registerSpriteSet} 而不是 {@code registerSpecial}：雪花要按寿命轮换
 * {@code particles/frost_flake.json} 里那 8 张 sprite（与原版 {@code snowflake.json} 同一组
 * {@code minecraft:generic_0..7}），得让游戏把它们切好递进来。粒子颜色也不动——
 * 原版工厂自己会 {@code setColor(0.923, 0.964, 0.999)}，就是现在玩家看到的那层霜白。
 * <p>
 * 整个类只在客户端加载（{@code value = Dist.CLIENT}），专用服务端不会碰到 {@code ParticleEngine} 这些客户端类。
 */
@EventBusSubscriber(modid = Yunxian.MODID, value = Dist.CLIENT)
public final class FrostFlakeParticles {

    private FrostFlakeParticles() {
    }

    @SubscribeEvent
    public static void registerProviders(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(ModParticles.FROST_FLAKE.get(), FrostFlakeParticles::provider);
    }

    /**
     * 原版工厂只借来用一下，速度一律抹平。
     * <p>
     * 不能直接把 {@code SnowflakeParticle.Provider} 注册进来：它自己没有「请求改速度」的槽位，
     * 想动手只能在这一层把参数换掉，再转调它。
     */
    private static ParticleProvider<SimpleParticleType> provider(SpriteSet sprites) {
        SnowflakeParticle.Provider vanilla = new SnowflakeParticle.Provider(sprites);
        return (type, level, x, y, z, xSpeed, ySpeed, zSpeed) ->
                vanilla.createParticle(type, level, x, y, z, 0.0, 0.0, 0.0);
    }
}
