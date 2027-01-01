package cc.novoline.modules.misc;

import java.io.File;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Queue;
import java.util.concurrent.TimeUnit;

public final class PhoneForwardTest {
    private static final String HDC = "E:\\Dev Tools\\hdc.exe";
    private static final String ADB = "E:\\Android SDK\\adb.exe";
    private static final String ADDRESS = "192.0.2.1:5555";
    private static final String TCP = "tcp:18877";

    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }

    private static final class Script implements PhoneForward.Command {
        final Queue<String[]> commands = new ArrayDeque<>();
        final Queue<String> responses = new ArrayDeque<>();

        void expect(String result, String... command) {
            commands.add(command);
            responses.add(result);
        }

        @Override
        public String run(String... args) {
            check(Arrays.equals(commands.remove(), args), "Incorrect command " + Arrays.toString(args));
            return responses.remove();
        }
    }

    public static void main(String[] args) throws Exception {
        if (args.length > 0) {
            // Child process used to test the real ProcessBuilder without a device.
            if ("sleep".equals(args[0])) Thread.sleep(10000);
            if ("large".equals(args[0])) System.out.write(new byte[131072]);
            System.err.print("* daemon started successfully\n");
            System.out.print(args[0]);
            if ("18877".equals(args[0])) System.exit(1);
            return;
        }
        wireless();
        usb();
        process();
        System.out.println("PhoneForwardTest passed");
    }

    private static void wireless() {
        Script script = new Script();
        for (String invalid : Arrays.asList("", "bad", "-t", "192.0.2.1:0", "192.0.2.1:65536",
                "192.0.2.1:5555 extra", "999.0.2.1:5555", "\"192.0.2.1:5555\"")) {
            check(PhoneForward.open(script, HDC, ADB, invalid, () -> false) == null, "invalid wireless target");
        }
        script.expect("Connect OK", HDC, "tconn", ADDRESS);
        check(PhoneForward.open(script, HDC, ADB, ADDRESS, script.commands::isEmpty) == null,
                "disable during connect must not start a forward");
        script.expect("disconnected", HDC, "tconn", ADDRESS);
        script.expect("not connected to " + ADDRESS, ADB, "connect", ADDRESS);
        check(PhoneForward.open(script, HDC, ADB, ADDRESS, () -> false) == null, "failed connect must not try USB");

        script.expect("[Fail]Connect failed.", HDC, "tconn", ADDRESS);
        script.expect("already connected to " + ADDRESS, ADB, "connect", ADDRESS);
        script.expect("", ADB, "forward", "--list");
        script.expect("18877", ADB, "-s", ADDRESS, "forward", "--no-rebind", TCP, TCP);
        PhoneForward adb = PhoneForward.open(script, HDC, ADB, ADDRESS, () -> false);
        check(adb != null && !adb.harmony, "adb fallback");
        script.expect(ADDRESS + " " + TCP + " " + TCP, ADB, "forward", "--list");
        script.expect("", ADB, "-s", ADDRESS, "forward", "--remove", TCP);
        adb.remove();

        script.expect("Connect OK.", HDC, "tconn", ADDRESS);
        script.expect("[Empty]", HDC, "fport", "ls");
        script.expect("Forwardport result:OK.", HDC, "-t", ADDRESS, "fport", TCP, TCP);
        PhoneForward hdc = PhoneForward.open(script, HDC, ADB, ADDRESS, () -> false);
        check(hdc != null && hdc.harmony, "hdc wireless target");
        String rule = ADDRESS + "\t" + TCP + " " + TCP + " [Forward]";
        script.expect(rule, HDC, "fport", "ls");
        script.expect("", HDC, "-t", ADDRESS, "fport", "rm", TCP, TCP);
        hdc.remove();

        script.expect("[Info]Target is connected, repeat opration", HDC, "tconn", ADDRESS);
        script.expect(rule, HDC, "fport", "ls");
        PhoneForward.open(script, HDC, ADB, ADDRESS, () -> false).remove();
        check(script.commands.isEmpty(), "missing wireless command");
    }

    private static void usb() {
        Script script = new Script();
        check(PhoneForward.open(script, null, null, null, () -> false) == null, "absent tools");
        script.expect("deviceA\ndeviceB", HDC, "list", "targets");
        script.expect("error: device offline", ADB, "get-serialno");
        check(PhoneForward.open(script, HDC, ADB, null, () -> false) == null, "ambiguous or offline devices");

        script.expect("device", HDC, "list", "targets");
        script.expect("device tcp:18877 tcp:18877 [Reverse]", HDC, "fport", "ls");
        script.expect("[Fail]TCP Port listen failed at 18877.", HDC, "-t", "device", "fport", TCP, TCP);
        script.expect("device", ADB, "get-serialno");
        script.expect("other tcp:18877 tcp:18877", ADB, "forward", "--list");
        script.expect("cannot bind to 18877", ADB, "-s", "device", "forward", "--no-rebind", TCP, TCP);
        check(PhoneForward.open(script, HDC, ADB, null, () -> false) == null, "busy port is not success");

        script.expect("device", ADB, "get-serialno");
        script.expect("", ADB, "forward", "--list");
        script.expect("", ADB, "-s", "device", "forward", "--no-rebind", TCP, TCP);
        PhoneForward adb = PhoneForward.open(script, null, ADB, null, () -> false);
        check(adb != null, "silent adb success");
        script.expect("device tcp:18877 tcp:1234", ADB, "forward", "--list");
        adb.remove();
        check(script.commands.isEmpty(), "missing USB command");
    }

    private static String child(long timeout, String arg) {
        String java = new File(System.getProperty("java.home"), "bin/java").getPath();
        return PhoneForward.run(timeout, java, "-cp", System.getProperty("java.class.path"),
                PhoneForwardTest.class.getName(), arg);
    }

    private static void process() {
        check("one argument".equals(child(5000, "one argument")), "argument or daemon banner");
        check(child(5000, "18877") == null, "failure exit with plausible output");
        check(child(5000, "large") == null, "oversized output");
        long start = System.nanoTime();
        check(child(300, "sleep") == null, "timeout");
        check(TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start) < 4000, "blocked on EOF");
    }
}
