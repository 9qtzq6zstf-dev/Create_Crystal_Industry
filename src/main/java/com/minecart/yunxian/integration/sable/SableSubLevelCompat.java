package com.minecart.yunxian.integration.sable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;

/**
 * 「Sable」（机械动力：航空学的物理结构底座）的可选兼容：把普通世界坐标和物理结构（sublevel）的局部坐标互相换算。
 * <p>
 * Sable 的物理结构（飞船、载具）不是实体，它的方块与方块实体仍然存放在<b>同一个 {@link Level} 的 plot 区块里</b>，
 * {@code worldPosition}、{@code level.getBlockState}、{@code level.clip} 用的全都是 plot 局部坐标；
 * 而物品、生物这些实体始终待在主世界坐标里，两边只靠 sublevel 的 {@code logicalPose()} 做刚体变换。
 * 所以"按 {@code worldPosition} 算出来的方块坐标 AABB / 射线"去和实体位置比较，在物理结构上必然对不上，
 * 需要先把实体的世界坐标投回该结构自己的坐标系里再比（吸尘器侧的用法见
 * {@code MechanicalCleanerBlockEntity#toLocalSpace}）。
 * <p>
 * 另外 Sable 把 {@code ServerLevel#addFreshEntity} 里落在 plot 上的实体"踢"回了世界坐标
 * （{@code EntitySubLevelUtil#kickEntity}），因此掉落物事件拿到的是世界坐标，而"掉落物直接入库存"是从世界点
 * 沿六轴找吸尘器的——这里提供 {@link #checkInAnySpace}，让那段查找能顺着 Sable 自己的
 * {@code getAllIntersecting} 把点投进每个物理结构再各扫一遍。
 * <p>
 * <b>为什么用反射</b>：航空学只是运行期的可选项，本模组没有也不该为它加编译期依赖（与
 * {@code FluidPackageCompat} 同一套做法）。真正用到的只有 Sable 的 {@code Sable.HELPER} 与几个
 * {@code companion} 数学类；没装时一次 {@link ModList} 判断就短路，行为与兼容层缺席时完全一致。
 */
public final class SableSubLevelCompat {

    private static final String MOD_ID = "sable";
    private static final String HELPER_CLASS = "dev.ryanhcode.sable.Sable";
    private static final String COMPANION = "dev.ryanhcode.sable.companion.";
    private static final String BOUNDS_3D = COMPANION + "math.BoundingBox3d";
    private static final String BOUNDS_3DC = COMPANION + "math.BoundingBox3dc";
    private static final String POSE_3DC = COMPANION + "math.Pose3dc";
    private static final String SUB_LEVEL_ACCESS = COMPANION + "SubLevelAccess";

    /** 已经确认查不到（没装模组 / 版本对不上）：之后一律走原版路径 */
    private static boolean unavailable;

    /** 已经解析成功 */
    private static boolean resolved;

    private static Object helper;

    /** {@code getContaining(Level, Vec3i)} → 该 plot 坐标所属的 sublevel（主世界坐标恒为 null） */
    private static Method getContaining;
    /** {@code getAllIntersecting(Level, BoundingBox3dc)} → 世界包围盒碰到的所有 sublevel */
    private static Method getAllIntersecting;
    /** {@code BoundingBox3d(BlockPos)} */
    private static Constructor<?> boundsOfBlockPos;
    /** {@code SubLevelAccess#logicalPose()} */
    private static Method logicalPose;
    /** {@code Pose3dc#transformPosition(Vec3)} */
    private static Method transformPosition;
    /** {@code Pose3dc#transformPositionInverse(Vec3)} */
    private static Method transformPositionInverse;

    private SableSubLevelCompat() {
    }

    /** 一次坐标空间的试探：{@code point} 是当前空间里的坐标（主世界，或某个物理结构的 plot 坐标）。 */
    @FunctionalInterface
    public interface SpaceCheck {
        boolean test(Vec3 point);
    }

    /**
     * 该坐标所在的物理结构；没装 Sable、或它不在任何物理结构里时返回 {@code null}。
     * <p>
     * 注意 Sable 只按<b>区块所在的 plot</b> 查（{@code getContaining(Level, Vec3i)} 内部就是
     * {@code plotContainer.getPlot(x >> 4, z >> 4)}），所以传进来的必须是这台机器自己的
     * {@code worldPosition}——用实体位置或换算后的世界坐标是查不到的。
     */
    public static Object subLevelAt(Level level, BlockPos pos) {
        if (level == null || pos == null || !resolve())
            return null;
        try {
            return getContaining.invoke(helper, level, pos);
        } catch (ReflectiveOperationException | RuntimeException e) {
            disable();
            return null;
        }
    }

    /** 把物理结构里的局部坐标换成世界坐标；{@code subLevel} 为 {@code null} 时原样返回。 */
    public static Vec3 toWorld(Object subLevel, Vec3 localPoint) {
        return transform(subLevel, localPoint, transformPosition);
    }

    /** 把世界坐标换成物理结构里的局部坐标；{@code subLevel} 为 {@code null} 时原样返回。 */
    public static Vec3 toLocal(Object subLevel, Vec3 worldPoint) {
        return transform(subLevel, worldPoint, transformPositionInverse);
    }

    /**
     * 依次在「主世界」和「每个把该点罩在世界包围盒里的物理结构」各自的坐标系里试一次，命中即停。
     * <p>
     * 主世界那一次永远先跑（也就是不装 Sable 时的原行为），之后的物理结构来自 Sable 自己的
     * {@code getAllIntersecting}——它按世界包围盒查，所以"点落在物理结构外面"时不会误进 plot 坐标系。
     * 任何反射异常都让兼容层自我关闭并退回主世界结果，不连累调用方。
     */
    public static boolean checkInAnySpace(Level level, Vec3 worldPoint, SpaceCheck check) {
        if (worldPoint == null)
            return false;
        if (check.test(worldPoint))
            return true;
        if (level == null || !resolve())
            return false;
        try {
            Object bounds = boundsOfBlockPos.newInstance(BlockPos.containing(worldPoint));
            Object found = getAllIntersecting.invoke(helper, level, bounds);
            if (!(found instanceof Iterable<?> subLevels))
                return false;
            for (Object subLevel : subLevels) {
                Vec3 local = toLocal(subLevel, worldPoint);
                if (local != null && check.test(local))
                    return true;
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            disable();
        }
        return false;
    }

    private static Vec3 transform(Object subLevel, Vec3 point, Method poseMethod) {
        if (subLevel == null || point == null || poseMethod == null || logicalPose == null)
            return point;
        try {
            Object pose = logicalPose.invoke(subLevel);
            if (pose == null)
                return point;
            Object result = poseMethod.invoke(pose, point);
            return result instanceof Vec3 vec ? vec : point;
        } catch (ReflectiveOperationException | RuntimeException e) {
            disable();
            return point;
        }
    }

    private static boolean resolve() {
        if (resolved)
            return true;
        if (unavailable)
            return false;
        // 加载早期的 ModList 可能还没建好，这时候不能就此判"没装"，留到下次再问
        if (ModList.get() == null || !ModList.get().isLoaded(MOD_ID))
            return false;
        unavailable = true;
        try {
            helper = Class.forName(HELPER_CLASS).getField("HELPER").get(null);
            if (helper == null)
                return false;
            Class<?> companion = helper.getClass();
            getContaining = companion.getMethod("getContaining", Level.class, Vec3i.class);
            getAllIntersecting = companion.getMethod("getAllIntersecting", Level.class, Class.forName(BOUNDS_3DC));
            boundsOfBlockPos = Class.forName(BOUNDS_3D).getConstructor(BlockPos.class);
            logicalPose = Class.forName(SUB_LEVEL_ACCESS).getMethod("logicalPose");
            Class<?> pose = Class.forName(POSE_3DC);
            transformPosition = pose.getMethod("transformPosition", Vec3.class);
            transformPositionInverse = pose.getMethod("transformPositionInverse", Vec3.class);
            resolved = true;
            unavailable = false;
            return true;
        } catch (ReflectiveOperationException | RuntimeException e) {
            disable();
            return false;
        }
    }

    private static void disable() {
        unavailable = true;
        resolved = false;
        helper = null;
        getContaining = null;
        getAllIntersecting = null;
        boundsOfBlockPos = null;
        logicalPose = null;
        transformPosition = null;
        transformPositionInverse = null;
    }
}
