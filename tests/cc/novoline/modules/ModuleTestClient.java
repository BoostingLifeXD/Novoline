package cc.novoline.modules;

import cc.novoline.Novoline;
import cc.novoline.gui.screen.setting.Manager;
import cc.novoline.gui.screen.setting.Setting;
import cc.novoline.utils.notifications.NotificationManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.init.Bootstrap;
import net.minecraft.world.World;

import java.lang.reflect.Field;

/** Test-only client for running module handlers in an isolated JVM without opening a window. */
public final class ModuleTestClient {
    public final Minecraft mc;
    public final ModuleManager modules;

    public ModuleTestClient() throws Exception {
        mc = allocate(Minecraft.class);
        set(Minecraft.class, null, "theMinecraft", mc);
        set(Minecraft.class, mc, "mcThread", Thread.currentThread());
        Bootstrap.register();
        mc.world = allocate(WorldClient.class);
        set(World.class, mc.world, "isRemote", true);
        Novoline client = allocate(Novoline.class);
        set(Novoline.class, null, "INSTANCE", client);
        set(Novoline.class, client, "mc", mc);
        set(Novoline.class, client, "notificationManager", new NotificationManager());
        modules = new ModuleManager(client, 3);
        client.setModuleManager(modules);
    }

    public static Setting setting(AbstractModule module, String name) {
        return Manager.getSettingsByMod(module).stream().filter(s -> name.equals(s.getName()))
                .findFirst().orElseThrow(() -> new AssertionError("Missing setting " + name));
    }

    public static <T> T allocate(Class<T> type) throws ReflectiveOperationException {
        Class<?> unsafe = Class.forName("sun.misc.Unsafe");
        Field field = unsafe.getDeclaredField("theUnsafe");
        field.setAccessible(true);
        return type.cast(unsafe.getMethod("allocateInstance", Class.class).invoke(field.get(null), type));
    }

    private static void set(Class<?> type, Object target, String name, Object value) throws Exception {
        Field field = type.getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }

    public static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
