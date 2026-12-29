package cc.novoline.gui.screen.login;

/** Tracks login attempt identity and cooldown without depending on Minecraft. */
final class LoginAttemptGate {

    private final long cooldownMs;
    private long lastAttemptAt;
    private boolean hasAttempted;
    private Thread activeAttempt;

    LoginAttemptGate(long cooldownMs) {
        this.cooldownMs = cooldownMs;
    }

    boolean canStart(long now) {
        return activeAttempt == null && (!hasAttempted || now - lastAttemptAt >= cooldownMs);
    }

    boolean begin(Thread attempt, long now) {
        if (attempt == null || !canStart(now)) {
            return false;
        }
        activeAttempt = attempt;
        lastAttemptAt = now;
        hasAttempted = true;
        return true;
    }

    boolean complete(Thread attempt, boolean screenIsCurrent) {
        if (!screenIsCurrent || activeAttempt != attempt) {
            return false;
        }
        activeAttempt = null;
        return true;
    }

    void close() {
        activeAttempt = null;
    }
}
