package com.createcrystalindustry.resonance;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 软兼容（流体包裹 / 机巧新生在编译期不可见）代码用的最小反射工具：
 * 按名字读取字段、调用无参方法，找不到时返回 {@code null}。
 */
public final class CompatReflection {

    private static final Map<String, Field> FIELDS = new ConcurrentHashMap<>();
    private static final Map<String, Method> METHODS = new ConcurrentHashMap<>();

    private CompatReflection() {
    }

    public static Object readField(Object target, String name) {
        if (target == null)
            return null;
        Class<?> type = target.getClass();
        Field field = FIELDS.computeIfAbsent(type.getName() + "#" + name, key -> findField(type, name));
        if (field == null)
            return null;
        try {
            return field.get(target);
        } catch (Throwable ignored) {
            return null;
        }
    }

    public static Object invokeNoArg(Object target, String name) {
        if (target == null)
            return null;
        Class<?> type = target.getClass();
        Method method = METHODS.computeIfAbsent(type.getName() + "#" + name + "()", key -> findMethod(type, name));
        if (method == null)
            return null;
        try {
            return method.invoke(target);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static Field findField(Class<?> type, String name) {
        for (Class<?> current = type; current != null; current = current.getSuperclass()) {
            try {
                Field field = current.getDeclaredField(name);
                field.setAccessible(true);
                return field;
            } catch (NoSuchFieldException ignored) {
                // keep walking up
            }
        }
        return null;
    }

    private static Method findMethod(Class<?> type, String name) {
        for (Class<?> current = type; current != null; current = current.getSuperclass()) {
            // 先找接口：有些类声明了引用未安装软依赖类型（如 CC 的 IPeripheral）的
            // lambda/synthetic 方法，对这个类调 getDeclaredMethod 会枚举全部声明方法并抛
            // NoClassDefFoundError。接口方法（如 ResourcePackager#owner）本身干净，
            // 且 Method.invoke 仍会虚拟分派到实现类。
            Method fromInterface = findMethodInInterfaces(current, name);
            if (fromInterface != null)
                return fromInterface;
            try {
                Method method = current.getDeclaredMethod(name);
                method.setAccessible(true);
                return method;
            } catch (NoSuchMethodException ignored) {
                // keep walking up
            } catch (Throwable ignored) {
                // 类声明中含缺失的可选依赖类型时跳过这个类，继续向上找
            }
        }
        return null;
    }

    private static Method findMethodInInterfaces(Class<?> type, String name) {
        for (Class<?> iface : type.getInterfaces()) {
            try {
                Method method = iface.getDeclaredMethod(name);
                method.setAccessible(true);
                return method;
            } catch (NoSuchMethodException ignored) {
                Method nested = findMethodInInterfaces(iface, name);
                if (nested != null)
                    return nested;
            } catch (Throwable ignored) {
                // 接口声明同样可能引用缺失的可选依赖类型，跳过继续找嵌套接口
                Method nested = findMethodInInterfaces(iface, name);
                if (nested != null)
                    return nested;
            }
        }
        return null;
    }
}
