package cc.novoline.auth;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;

/** Exercise registry failures without reading machine or account data. */
public final class HwIdTest {
    private static final String ROW = "    MachineGuid    REG_SZ    example\r\n";

    public static void main(String[] args) throws Exception {
        check("example".equals(HwId.readMachineGuid(new Query("header\r\n" + ROW, 0))), "normal result");
        check(HwId.readMachineGuid(new Query(ROW, 1)) == null, "failed query");
        check(HwId.readMachineGuid(new Query("MachineGuidOther REG_SZ bad\nMachineGuid REG_NONE bad", 0)) == null,
                "unrelated or malformed output");
        Query stalled = new Query(ROW, -1);
        check(HwId.readMachineGuid(stalled) == null && stalled.destroyed && stalled.closed, "timeout cleanup");
        Query interrupted = new Query(ROW, -2);
        check(HwId.readMachineGuid(interrupted) == null && interrupted.destroyed && interrupted.closed,
                "interrupt cleanup");
        check(Thread.interrupted(), "preserve interrupt flag");
        System.out.println("PASS hardware ID registry result, timeout, interruption and fallback");
    }

    private static final class Query extends Process {
        private final String text;
        private final int status;
        private boolean waited, destroyed, closed;

        Query(String text, int status) {
            this.text = text;
            this.status = status;
        }

        @Override public boolean waitFor(long timeout, TimeUnit unit) throws InterruptedException {
            check(timeout > 0 && unit.toMillis(timeout) <= 5000, "finite timeout");
            waited = true;
            if (status == -2) throw new InterruptedException();
            return status >= 0;
        }

        @Override public InputStream getInputStream() {
            return new ByteArrayInputStream(text.getBytes(StandardCharsets.UTF_8)) {
                @Override public int read(byte[] b, int off, int len) {
                    check(waited && status == 0, "do not read a stalled or failed query");
                    return super.read(b, off, len);
                }
                @Override public void close() { closed = true; }
            };
        }

        @Override public int exitValue() {
            if (isAlive()) throw new IllegalThreadStateException();
            return status;
        }
        @Override public boolean isAlive() { return status < 0 && !destroyed; }
        @Override public void destroy() { destroyed = true; }
        @Override public int waitFor() { throw new AssertionError("unbounded wait"); }
        @Override public OutputStream getOutputStream() { throw new AssertionError(); }
        @Override public InputStream getErrorStream() { throw new AssertionError(); }
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
