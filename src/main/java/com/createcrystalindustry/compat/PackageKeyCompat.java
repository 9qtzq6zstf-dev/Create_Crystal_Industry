package com.createcrystalindustry.compat;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.fluids.FluidStack;

/**
 * 「流体包裹」与「机巧新生」把流体/气体转成 key 物品的软兼容入口。
 *
 * <p>两个模组都不在本模组的编译依赖里，因此只按类名反射：流体用
 * {@code PackageResourceTypes.createFluidKey(FluidStack)}（返回 FluidProxyItem 流体 key），
 * 气体用 {@code VirtualGasItems.createVirtualItem(GasStack)}（返回虚拟气体物品）。
 * 模组缺失、类/方法找不到或模组内部拒绝转换时统一返回空，绝不影响 JEI 里的物品产物。</p>
 */
public final class PackageKeyCompat {

    private static final String FL_MOD_ID = "fluidlogistics";
    private static final String FL_PACKAGE_RESOURCE_TYPES =
            "com.yision.fluidlogistics.api.packager.PackageResourceTypes";
    private static final String CCB_MOD_ID = "createcraftedbeginning";
    private static final String CCB_GAS_STACK = "net.ty.createcraftedbeginning.api.gas.GasStack";
    private static final String CCB_VIRTUAL_GAS_ITEMS =
            "net.ty.createcraftedbeginning.content.airtights.gasfilter.VirtualGasItems";

    private static boolean fluidResolved;
    private static boolean fluidUnavailable;
    private static Method createFluidKey;

    private static boolean gasResolved;
    private static boolean gasUnavailable;
    private static Class<?> gasStackClass;
    private static Method createVirtualGasItem;

    private PackageKeyCompat() {}

    /** 流体 → 流体包裹的流体 key 物品；模组缺失或该流体没有对应 key 时返回空。 */
    public static ItemStack fluidKey(FluidStack fluid) {
        if (fluid == null || fluid.isEmpty() || !resolveFluid())
            return ItemStack.EMPTY;
        try {
            Object result = createFluidKey.invoke(null, fluid);
            return result instanceof ItemStack stack && !stack.isEmpty()
                    ? stack.copyWithCount(1)
                    : ItemStack.EMPTY;
        } catch (InvocationTargetException e) {
            // 模组内部拒绝（例如该流体没有注册 key）：跳过这一项，不标记兼容层失效
            return ItemStack.EMPTY;
        } catch (ReflectiveOperationException | RuntimeException e) {
            fluidUnavailable = true;
            createFluidKey = null;
            return ItemStack.EMPTY;
        }
    }

    /** 这个 JEI 原料是不是「机巧新生」的气体栈。 */
    public static boolean isGasStack(Object ingredient) {
        return ingredient != null && resolveGas() && gasStackClass.isInstance(ingredient);
    }

    /** 气体 → 机巧新生的虚拟气体物品；模组缺失或转换失败时返回空。 */
    public static ItemStack gasKey(Object gasStack) {
        if (!isGasStack(gasStack))
            return ItemStack.EMPTY;
        try {
            Object result = createVirtualGasItem.invoke(null, gasStack);
            return result instanceof ItemStack stack && !stack.isEmpty()
                    ? stack.copyWithCount(1)
                    : ItemStack.EMPTY;
        } catch (InvocationTargetException e) {
            return ItemStack.EMPTY;
        } catch (ReflectiveOperationException | RuntimeException e) {
            gasUnavailable = true;
            gasStackClass = null;
            createVirtualGasItem = null;
            return ItemStack.EMPTY;
        }
    }

    private static boolean resolveFluid() {
        if (fluidResolved)
            return !fluidUnavailable;
        fluidResolved = true;
        if (!isLoaded(FL_MOD_ID)) {
            fluidUnavailable = true;
            return false;
        }
        try {
            Class<?> api = Class.forName(FL_PACKAGE_RESOURCE_TYPES);
            Method method = api.getMethod("createFluidKey", FluidStack.class);
            if (!Modifier.isStatic(method.getModifiers())) {
                fluidUnavailable = true;
                return false;
            }
            createFluidKey = method;
            return true;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            fluidUnavailable = true;
            return false;
        }
    }

    private static boolean resolveGas() {
        if (gasResolved)
            return !gasUnavailable;
        gasResolved = true;
        if (!isLoaded(CCB_MOD_ID)) {
            gasUnavailable = true;
            return false;
        }
        try {
            Class<?> stackClass = Class.forName(CCB_GAS_STACK);
            Class<?> items = Class.forName(CCB_VIRTUAL_GAS_ITEMS);
            Method method = items.getMethod("createVirtualItem", stackClass);
            if (!Modifier.isStatic(method.getModifiers())) {
                gasUnavailable = true;
                return false;
            }
            gasStackClass = stackClass;
            createVirtualGasItem = method;
            return true;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            gasUnavailable = true;
            return false;
        }
    }

    private static boolean isLoaded(String modId) {
        return ModList.get() != null && ModList.get().isLoaded(modId);
    }
}
