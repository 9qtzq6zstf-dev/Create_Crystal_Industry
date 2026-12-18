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
            try {
                Method method = current.getDeclaredMethod(name);
                method.setAccessible(true);
                return method;
            } catch (NoSuchMethodException ignored) {
                // keep looking: default methods may live on interfaces
            }
            Method fromInterface = findMethodInInterfaces(current, name);
            if (fromInterface != null)
                return fromInterface;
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
            }
        }
        return null;
    }
}
