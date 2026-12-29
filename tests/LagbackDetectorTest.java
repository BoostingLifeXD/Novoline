package cc.novoline.modules;

import cc.novoline.Novoline;
import cc.novoline.events.EventManager;
import cc.novoline.events.events.PacketEvent;
import cc.novoline.gui.screen.setting.Manager;
import cc.novoline.modules.configurations.property.object.BooleanProperty;
import cc.novoline.modules.configurations.property.object.PropertyFactory;
import cc.novoline.modules.exploits.LagbackDetector;
import cc.novoline.modules.visual.ClickGUI;
import cc.novoline.modules.visual.HUD;
import cc.novoline.utils.notifications.Notification;
import cc.novoline.utils.notifications.NotificationManager;
import cc.novoline.utils.notifications.NotificationType;
import net.minecraft.client.Minecraft;
import net.minecraft.network.play.server.S00PacketKeepAlive;
import net.minecraft.network.play.server.S08PacketPlayerPosLook;

import java.lang.reflect.Field;
import java.util.List;

/** Exercises real module registration and notifications without starting Minecraft. */
public final class LagbackDetectorTest {
    public static void main(String[] args) throws Exception {
        NotificationManager notifications = new NotificationManager();
        LagbackDetector detector = createDetector(notifications);
        List<Notification> queue = notifications.getNotifications();
        BooleanProperty lagCheck = option(detector, "LAG_CHECK");
        BooleanProperty alerts = option(detector, "ALERTS");
        check(lagCheck.get() && alerts.get(), "defaults");

        PacketEvent correction = new PacketEvent(new S08PacketPlayerPosLook(), PacketEvent.State.INCOMING);
        EventManager.call(correction);
        check(queue.isEmpty(), "initially disabled");
        detector.enable();
        expect(queue, NotificationType.SUCCESS);

        EventManager.call(new PacketEvent(correction.getPacket(), PacketEvent.State.OUTGOING));
        EventManager.call(new PacketEvent(new S00PacketKeepAlive(), PacketEvent.State.INCOMING));
        check(queue.isEmpty(), "unrelated packets");
        EventManager.call(correction);
        check(!correction.isCancelled(), "cancelled correction");
        expect(queue, NotificationType.WARNING);

        lagCheck.set(false);
        EventManager.call(correction);
        check(queue.isEmpty(), "check disabled");
        lagCheck.set(true);
        alerts.set(false);
        EventManager.call(correction);
        check(queue.isEmpty(), "alerts muted");
        alerts.set(true);

        detector.disable();
        expect(queue, NotificationType.ERROR);
        EventManager.call(correction);
        check(queue.isEmpty(), "disabled");
        detector.enable();
        expect(queue, NotificationType.SUCCESS);
        correction.setCancelled(true);
        EventManager.call(correction);
        check(correction.isCancelled(), "overrode another listener's cancellation");
        expect(queue, NotificationType.WARNING);
        detector.disable();
        System.out.println("PASS LagbackDetector packet filtering, notifications and toggles");
    }

    private static void expect(List<Notification> queue, NotificationType type) {
        check(queue.size() == 1 && queue.get(0).getType() == type, "expected one " + type);
        queue.clear();
    }

    private static BooleanProperty option(LagbackDetector detector, String name) {
        return Manager.getSettingsByMod(detector).stream().filter(setting -> name.equals(setting.getName()))
                .findFirst().get().getCheckBoxProperty();
    }

    private static LagbackDetector createDetector(NotificationManager notifications) throws Exception {
        Minecraft mc = allocate(Minecraft.class);
        set(Minecraft.class, null, "theMinecraft", mc);
        set(Minecraft.class, mc, "mcThread", Thread.currentThread());
        Novoline client = allocate(Novoline.class);
        set(Novoline.class, null, "INSTANCE", client);
        set(Novoline.class, client, "mc", mc);
        set(Novoline.class, client, "notificationManager", notifications);
        ModuleManager modules = new ModuleManager(client, 3);
        client.setModuleManager(modules);
        modules.register("click-gui", ClickGUI::new);

        // enable() queries the HUD for layout. Skip its physical screen size lookup.
        HUD hud = allocate(HUD.class);
        set(AbstractModule.class, hud, "mc", mc);
        set(AbstractModule.class, hud, "novoline", client);
        set(HUD.class, hud, "hudFont", PropertyFactory.createString("Client"));
        set(HUD.class, hud, "nSounds", PropertyFactory.booleanFalse());
        modules.register("hud", manager -> hud);
        modules.register("lagback-detector", LagbackDetector::new);
        return modules.getModule(LagbackDetector.class);
    }

    private static void set(Class<?> type, Object target, String name, Object value) throws Exception {
        Field field = type.getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }

    private static <T> T allocate(Class<T> type) throws ReflectiveOperationException {
        Class<?> unsafe = Class.forName("sun.misc.Unsafe");
        Field field = unsafe.getDeclaredField("theUnsafe");
        field.setAccessible(true);
        return type.cast(unsafe.getMethod("allocateInstance", Class.class).invoke(field.get(null), type));
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
