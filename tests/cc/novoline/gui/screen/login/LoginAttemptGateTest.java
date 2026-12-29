package cc.novoline.gui.screen.login;

/** Deterministic login failure regression checks; requires only a plain JDK. */
public final class LoginAttemptGateTest {

    private static final long COOLDOWN_MS = 1500L;

    public static void main(String[] args) {
        checkFailureAndRetry();
        checkClosedScreenIgnoresLateFailure();
        System.out.println("PASS login failure callback, cooldown, retry, duplicate completion, and stale screen");
    }

    private static void checkFailureAndRetry() {
        LoginAttemptGate gate = new LoginAttemptGate(COOLDOWN_MS);
        LoginUi ui = new LoginUi();
        Thread failedAttempt = new Thread();

        check(gate.begin(failedAttempt, 100L), "Initial attempt should start");
        check(!gate.canStart(100L), "Concurrent duplicate should be blocked");
        deliverFailure(gate, failedAttempt, true, ui);
        check(ui.errorCount == 1 && ui.buttonEnabled, "Failure should show one error and re-enable login");

        for (int tick = 0; tick < 20; tick++) {
            check(!gate.complete(failedAttempt, true), "A repeated completion must be ignored");
            ui.updateScreenTick();
        }
        check(ui.errorCount == 1, "Update ticks must not repeat the login error");
        check(!gate.canStart(100L + COOLDOWN_MS - 1), "Immediate retry should remain in cooldown");

        Thread retry = new Thread();
        check(gate.begin(retry, 100L + COOLDOWN_MS), "Retry should start at cooldown expiry");
        deliverFailure(gate, retry, true, ui);
        check(ui.errorCount == 2 && ui.buttonEnabled, "Retry failure should produce one new error");
    }

    private static void checkClosedScreenIgnoresLateFailure() {
        LoginAttemptGate gate = new LoginAttemptGate(COOLDOWN_MS);
        LoginUi ui = new LoginUi();
        Thread attempt = new Thread();
        check(gate.begin(attempt, 0L), "Attempt at time zero should start");
        gate.close();
        deliverFailure(gate, attempt, false, ui);
        check(ui.errorCount == 0 && !ui.buttonEnabled, "Closed screen must ignore late failure callback");
        check(gate.canStart(COOLDOWN_MS), "Closed attempt must not leave the gate running");
    }

    private static void deliverFailure(LoginAttemptGate gate, Thread attempt, boolean screenIsCurrent, LoginUi ui) {
        if (gate.complete(attempt, screenIsCurrent)) {
            ui.showError();
        }
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static final class LoginUi {
        private boolean buttonEnabled;
        private int errorCount;

        private void showError() {
            errorCount++;
            buttonEnabled = true;
        }

        private void updateScreenTick() {
            // Failed authentication has no per-tick transition in GuiLogin.updateScreen().
        }
    }
}
