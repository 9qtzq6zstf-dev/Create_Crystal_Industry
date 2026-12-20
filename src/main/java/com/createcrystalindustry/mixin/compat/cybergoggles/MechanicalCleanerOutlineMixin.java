package com.createcrystalindustry.mixin.compat.cybergoggles;

import com.createcrystalindustry.blockentity.MechanicalCleanerBlockEntity;
import com.simibubi.create.AllSpecialTextures;
import com.simibubi.create.content.kinetics.fan.AirCurrent;
import io.github.forgestove.create_cyber_goggles.api.OutlineRenderable;
import net.createmod.catnip.outliner.Outliner;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;

import static io.github.forgestove.create_cyber_goggles.content.goggles.Outliner.getColor;
import static io.github.forgestove.create_cyber_goggles.content.goggles.Outliner.getCycleIndex;
import static io.github.forgestove.create_cyber_goggles.content.goggles.Outliner.getNumberOfFlowBoxes;
import static io.github.forgestove.create_cyber_goggles.content.goggles.Outliner.getOffsetScale;

/**
 * 赛博护目镜（create_cyber_goggles）注视方块时的风场线框：让动力吸尘器也实现它的 {@link OutlineRenderable}。
 * <p>
 * 线框画法沿用 CCG 8.11.0 的 {@code EncasedFanBlockEntityMixin#ccg$render}（MIT，Copyright (c) ForgeStove，
 * 许可全文见 libs/create_cyber_goggles-LICENSE.txt），只多做了一步范围换算：鼓风机的
 * {@code AirCurrent.bounds} 从扇叶正前方起算，而吸尘器的 bounds 把自身格也包了进去
 * （{@code rebuildAirBounds}：worldPosition → relative(FACING, reach)，共 reach+1 格）。
 * 这里先切掉自身格，得到与鼓风机风场同口径的 fieldBounds，再用 CCG 的原公式画风场盒与流动框。
 * <p>
 * 本类只在装了 CCG 时才由 {@link CyberGogglesMixinPlugin} 应用；没装时不会被加载。
 */
@Mixin(MechanicalCleanerBlockEntity.class)
public abstract class MechanicalCleanerOutlineMixin implements OutlineRenderable {

    @Override
    public void ccg$render() {
        MechanicalCleanerBlockEntity cleaner = (MechanicalCleanerBlockEntity) (Object) this;
        AirCurrent airCurrent = cleaner.getAirCurrent();
        if (airCurrent == null || airCurrent.maxDistance <= 0)
            return;   // 没风（无转速 / 红石锁 / 满仓停摆 / 正前方被挡死）时不画，免得画出原点处的退化盒
        Direction direction = airCurrent.direction;
        AABB bounds = airCurrent.bounds;
        if (direction == null || bounds == null)
            return;

        Direction.Axis axis = direction.getAxis();
        boolean positive = direction.getAxisDirection().getStep() > 0;

        double axisMin = switch (axis) {
            case X -> bounds.minX;
            case Y -> bounds.minY;
            case Z -> bounds.minZ;
            default -> throw new MatchException(null, null);
        };
        double axisMax = switch (axis) {
            case X -> bounds.maxX;
            case Y -> bounds.maxY;
            case Z -> bounds.maxZ;
            default -> throw new MatchException(null, null);
        };

        // 自身格在风场轴上占 [axisMin, axisMin+1)（正方向）或 [axisMax-1, axisMax)（负方向）。切掉后
        // 近端（紧贴吸尘器出风口的那一面）到远端的长度正好是 maxDistance，与鼓风机的 bounds 长度一致。
        double nearEdge = positive ? axisMin + 1 : axisMax - 1;
        double farEdge = positive ? axisMax : axisMin;
        double fieldMin = Math.min(nearEdge, farEdge);
        double fieldMax = Math.max(nearEdge, farEdge);
        AABB fieldBounds = switch (axis) {
            case X -> new AABB(fieldMin, bounds.minY, bounds.minZ, fieldMax, bounds.maxY, bounds.maxZ);
            case Y -> new AABB(bounds.minX, fieldMin, bounds.minZ, bounds.maxX, fieldMax, bounds.maxZ);
            case Z -> new AABB(bounds.minX, bounds.minY, fieldMin, bounds.maxX, bounds.maxY, fieldMax);
            default -> throw new MatchException(null, null);
        };

        int color = getColor(airCurrent.pushing);
        Outliner outliner = Outliner.getInstance();
        outliner.showAABB("MechanicalCleanerAirBox" + this, fieldBounds)
                .withFaceTextures(AllSpecialTextures.CHECKERED, AllSpecialTextures.HIGHLIGHT_CHECKERED)
                .lineWidth(0.0625F)
                .colored(color);

        int numberOfFlowBoxes = getNumberOfFlowBoxes(airCurrent.maxDistance);
        long now = System.currentTimeMillis();
        boolean useMinSide = airCurrent.pushing == positive;
        for (int i = 0; i < numberOfFlowBoxes; i++) {
            double offsetScale = getOffsetScale(now, i, numberOfFlowBoxes);
            String id = "MechanicalCleanerAirFlowBox%s_%d_%d".formatted(this, i, getCycleIndex(now, i, numberOfFlowBoxes));
            double offsetDistance = airCurrent.maxDistance * offsetScale;
            double pos = useMinSide ? fieldMin + offsetDistance : fieldMax - offsetDistance;
            AABB flowBound = switch (axis) {
                case X -> new AABB(pos, fieldBounds.minY, fieldBounds.minZ, pos, fieldBounds.maxY, fieldBounds.maxZ);
                case Y -> new AABB(fieldBounds.minX, pos, fieldBounds.minZ, fieldBounds.maxX, pos, fieldBounds.maxZ);
                case Z -> new AABB(fieldBounds.minX, fieldBounds.minY, pos, fieldBounds.maxX, fieldBounds.maxY, pos);
                default -> throw new MatchException(null, null);
            };
            outliner.chaseAABB(id, flowBound)
                    .withFaceTextures(AllSpecialTextures.CHECKERED, AllSpecialTextures.HIGHLIGHT_CHECKERED)
                    .lineWidth(0.0625F)
                    .colored(color);
        }
    }
}
