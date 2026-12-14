package com.createcrystalindustry.registry;

import com.createcrystalindustry.Yunxian;
import com.createcrystalindustry.particle.FlameFlowParticleType;
import com.createcrystalindustry.particle.FrostFlakeParticleType;

import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * 本模组的粒子类型：{@code flame_flow}（火焰吐息里那股从嘴边喷出去的火与气）与
 * {@code frost_flake}（「冰封／灼寒」身边的霜花）。
 * <p>
 * <b>{@code flame_flow} 为什么非要自己注册一个</b>：Create 鼓风机气流的 {@code AirFlowParticle} 抄不了——它的工厂会拿落点去找
 * {@code IAirCurrentSource} 方块实体，找不到就把自己移除，所以它离了真正的鼓风机存在不了。
 * 而原版又没有任何「能带方向地广播」的粒子通道（见 {@link com.createcrystalindustry.particle.FlameFlowParticleData}
 * 的类注释），于是只能自己造一个。
 * <p>
 * <b>{@code frost_flake} 是另一个来由</b>：原版给效果粒子写死速度 {@code (1,1,1)}，而原版雪花拿它当初速，
 * 于是霜花会从玩家身上斜着抛出去（详见 {@link com.createcrystalindustry.effect.FrozenEffect#createParticleOptions}）。
 * 自己注册一个类型，客户端就能把速度按 0 转交给原版 {@code SnowflakeParticle.Provider}，外观不变、不再飞。
 * <p>
 * 贴图都不另找素材：{@code particles/flame_flow.json} 引用原版 {@code minecraft:generic_0..7}（Create 自己
 * {@code air_flow.json} 用的同一组 sprite），{@code particles/frost_flake.json} 也引用这同一组——原版
 * {@code snowflake.json} 用的就是它们。
 * 客户端那半（粒子本体与它的注册）在 {@code client/particle} 下。
 */
public final class ModParticles {

    public static final DeferredRegister<ParticleType<?>> PARTICLE_TYPES =
            DeferredRegister.create(Registries.PARTICLE_TYPE, Yunxian.MODID);

    public static final DeferredHolder<ParticleType<?>, FlameFlowParticleType> FLAME_FLOW =
            PARTICLE_TYPES.register("flame_flow", FlameFlowParticleType::new);

    /**
     * 声明成 {@link SimpleParticleType} 而不是 {@link FrostFlakeParticleType}：本类型不带数据，
     * 客户端那个原版 {@code SnowflakeParticle.Provider} 吃的正是 {@code ParticleProvider<SimpleParticleType>}，
     * 这样注册时不必再收窄泛型。
     */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> FROST_FLAKE =
            PARTICLE_TYPES.register("frost_flake", FrostFlakeParticleType::new);

    private ModParticles() {
    }

    public static void register(IEventBus modEventBus) {
        PARTICLE_TYPES.register(modEventBus);
    }
}
