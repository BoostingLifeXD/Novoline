package cc.novoline.utils.notifications;

import cc.novoline.Novoline;
import cc.novoline.modules.visual.HUD;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.util.ResourceLocation;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class NotificationManager {

    private final int DEFAULT_DELAY = 2_000;

    /* fields */
    private final List<Notification> NOTIFICATIONS = new CopyOnWriteArrayList<>();

    /* methods */
    public void update() {
        Minecraft mc = Minecraft.getInstance();
        double step = 500.0 / mc.getDebugFPS();
        int targetY = 50;
        for (Notification notification : NOTIFICATIONS) {
            if (notification.getY() < targetY) {
                notification.setY(Math.min(targetY, notification.getY() + 2 * step));
            } else if (notification.getY() > targetY) {
                notification.setY(Math.max(targetY, notification.getY() - step));
            }

            if (notification.isExtending()) {
                FontRenderer font = mc.fontRendererObj;
                int width = Math.max(font.getStringWidth(notification.getDisplayMessage(notification.getDelay())),
                        font.getStringWidth(notification.getCallReason())) + 36;
                notification.setX(Math.min(width, notification.getX() + step));
                notification.setExtending(notification.getX() < width);
                notification.getTimer().reset();
            } else if (notification.getTimer().time() >= notification.getDelay() + 150L) {
                notification.setX(Math.max(0, notification.getX() - 2 * step));
            }

            if (notification.getX() <= 0) {
                remove(notification);
            } else {
                targetY += 37;
            }
        }
    }

    public void pop(@NotNull String message, int delay, @Nullable NotificationType type) {
        pop(new Notification(message, delay, type));
    }

    public void pop(@NotNull String callReason, @NotNull String message, int delay, @Nullable NotificationType type) {
        pop(new Notification(callReason, message, delay, type));
    }

    private void pop(Notification notification) {
        Minecraft mc = Minecraft.getInstance();
        if (!mc.isCallingFromMinecraftThread()) {
            mc.addScheduledTask(() -> pop(notification));
            return;
        }

        for (Notification prevNotification : NOTIFICATIONS) {
            if (notification.getType() == prevNotification.getType()
                    && notification.getCallReason().equalsIgnoreCase(prevNotification.getCallReason())
                    && notification.getMessage().equalsIgnoreCase(prevNotification.getMessage())) {
                prevNotification.setExtending(true);
                prevNotification.getTimer().reset();
                return;
            }
        }

        add(notification);
        NotificationType type = notification.getType();
        if ((type == NotificationType.SUCCESS || type == NotificationType.ERROR)
                && Novoline.getInstance().getModuleManager().getModule(HUD.class).getnSounds().get()) {
            if (type == NotificationType.SUCCESS) {
                mc.getSoundHandler().playSound(PositionedSoundRecord.create(new ResourceLocation("random.pop"), 1.0F));
            } else {
                mc.getSoundHandler().playSound(PositionedSoundRecord.create(new ResourceLocation("random.orb"), 0.0F));
            }
        }
    }

    public void pop(@NotNull String message, @Nullable NotificationType type) {
        pop(message, DEFAULT_DELAY, type);
    }

    public void pop(@NotNull String callReason, @NotNull String message, @Nullable NotificationType type) {
        pop(callReason, message, DEFAULT_DELAY, type);
    }

    public void add(@NotNull Notification notification) {
        notification.setExtending(true);
        notification.getTimer().reset();

        NOTIFICATIONS.add(notification);
    }

    public void remove(@Nullable Notification notification) {
        NOTIFICATIONS.remove(notification);
    }

    public List<Notification> getNotifications() {
        return NOTIFICATIONS;
    }

}
