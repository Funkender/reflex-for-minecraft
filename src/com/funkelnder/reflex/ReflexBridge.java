package com.funkelnder.reflex;

/** Talks to Reflex AntiLag by reflection, so this mod still loads before it is installed. */
public final class ReflexBridge {
    private static volatile long sleeps;
    private static volatile long lastSleep;

    /** Called by the mixin after each sleep of the NVIDIA backend; a negative result means no driver sleep. */
    public static void driverSleep(long result) {
        if (result >= 0) {
            sleeps++;
            lastSleep = System.nanoTime();
        }
    }

    static boolean isEnabled() { return get("isReflexEnabled"); }

    static void setEnabled(boolean value) { set("isReflexEnabled", "setReflexEnabled", value); }

    static boolean isGsync() { return get("isVrrAutoFpsCap"); }

    static void setGsync(boolean value) { set("isVrrAutoFpsCap", "setVrrAutoFpsCap", value); }

    static int fpsLimit() {
        try {
            Object config = config().getField("INSTANCE").get(null);
            return (int) config().getMethod("getCustomFpsLimit").invoke(config);
        } catch (ReflectiveOperationException | LinkageError e) {
            return 0;
        }
    }

    static void setFpsLimit(int value) {
        try {
            Object config = config().getField("INSTANCE").get(null);
            if (fpsLimit() == value) return;
            config().getMethod("setCustomFpsLimit", int.class).invoke(config, value);
            config().getMethod("save").invoke(null);
            Class<?> manager = manager();
            manager.getMethod("onConfigChanged").invoke(manager.getField("INSTANCE").get(null));
        } catch (ClassNotFoundException e) {
            // Reflex is not installed yet: nothing to set
        } catch (ReflectiveOperationException | LinkageError e) {
            e.printStackTrace();
        }
    }

    private static boolean get(String getter) {
        try {
            Object config = config().getField("INSTANCE").get(null);
            return (boolean) config().getMethod(getter).invoke(config);
        } catch (ReflectiveOperationException | LinkageError e) {
            return false;
        }
    }

    private static void set(String getter, String setter, boolean value) {
        try {
            Object config = config().getField("INSTANCE").get(null);
            if ((boolean) config().getMethod(getter).invoke(config) == value) return;
            config().getMethod(setter, boolean.class).invoke(config, value);
            config().getMethod("save").invoke(null);
            Class<?> manager = manager();
            manager.getMethod("onConfigChanged").invoke(manager.getField("INSTANCE").get(null));
        } catch (ClassNotFoundException e) {
            // Reflex is not installed yet: nothing to switch
        } catch (ReflectiveOperationException | LinkageError e) {
            e.printStackTrace();
        }
    }

    public static String status() {
        try {
            config();
        } catch (ClassNotFoundException e) {
            return "§c[Reflex-Check] NICHT INSTALLIERT";
        }
        if (!isEnabled()) return "§e[Reflex-Check] AUS";
        try {
            Object manager = manager().getField("INSTANCE").get(null);
            String label = (String) manager().getMethod("getActiveBackendLabel").invoke(manager);
            if (label != null && label.contains("Reflex")) {
                boolean recent = sleeps > 0 && System.nanoTime() - lastSleep < 2_000_000_000L;
                return recent ? "§a[Reflex-Check] LÄUFT (" + label + ", Treiber-Sleeps: " + sleeps + ")"
                        : "§e[Reflex-Check] BEREIT, aber keine Treiber-Sleeps in den letzten 2 s";
            }
            Object tag = manager().getMethod("getInternalsTag").invoke(manager);
            return "§c[Reflex-Check] KEIN NVIDIA REFLEX (" + (label != null ? label : tag) + ")";
        } catch (ClassNotFoundException e) {
            return "§c[Reflex-Check] KEIN NVIDIA REFLEX (kein Vulkan-Backend)";
        } catch (ReflectiveOperationException | LinkageError e) {
            return "§c[Reflex-Check] Status nicht lesbar: " + e.getClass().getSimpleName();
        }
    }

    private static Class<?> config() throws ClassNotFoundException {
        return Class.forName("io.tythee.config.ModConfig");
    }

    private static Class<?> manager() throws ClassNotFoundException {
        return Class.forName("io.tythee.vulkan.VulkanLatencyManager");
    }
}
