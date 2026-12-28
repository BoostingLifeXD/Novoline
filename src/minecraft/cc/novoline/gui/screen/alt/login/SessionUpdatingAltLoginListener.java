package cc.novoline.gui.screen.alt.login;

import net.minecraft.client.Minecraft;
import net.minecraft.util.Session;

/**
 * @author xDelsy
 */
public abstract class SessionUpdatingAltLoginListener implements AltLoginListener {

    @Override
    public void onLoginSuccess(AltType type, Session session) {
        runOnMinecraftThread(() -> updateMinecraftSession(session));
    }

    protected final void runOnMinecraftThread(Runnable task) {
        final Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.isCallingFromMinecraftThread()) {
            task.run();
        } else {
            minecraft.addScheduledTask(task);
        }
    }

    private void updateMinecraftSession(Session newSession) {
        Minecraft.getInstance().session = newSession;
    }

}
