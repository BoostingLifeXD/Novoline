package cc.novoline.modules.misc;

import com.google.common.net.InetAddresses;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.BooleanSupplier;

/** One device's local forwarding rule. Only remove rules created by this client. */
final class PhoneForward {
    private static final String TCP = "tcp:" + PhoneSync.PORT;

    interface Command {
        /** Trimmed output, or null on launch failure, timeout or non-zero exit. */
        String run(String... args);
    }

    final boolean harmony;
    private final Command command;
    private final String executable;
    private final String target;
    private final boolean owned;

    private PhoneForward(Command command, String executable, boolean harmony, String target, boolean owned) {
        this.command = command;
        this.executable = executable;
        this.harmony = harmony;
        this.target = target;
        this.owned = owned;
    }

    static PhoneForward open(String address, BooleanSupplier cancelled) {
        try {
            return open(args -> run(5000, args), resolveTool("hdc"), resolveTool("adb"), address, cancelled);
        } catch (SecurityException unavailable) {
            return null;
        }
    }

    static PhoneForward open(Command command, String hdc, String adb, String address, BooleanSupplier cancelled) {
        // null selects USB. An incomplete wireless setting must not select an arbitrary device.
        if (address != null && !validAddress(address)) {
            return null;
        }

        PhoneForward forward = tryOpen(command, hdc, true, address, cancelled);
        return forward != null ? forward : tryOpen(command, adb, false, address, cancelled);
    }

    private static boolean validAddress(String address) {
        int colon = address.lastIndexOf(':');
        if (colon <= 0 || !address.substring(colon + 1).matches("[0-9]{1,5}")) {
            return false;
        }
        int port = Integer.parseInt(address.substring(colon + 1));
        String host = address.substring(0, colon);
        if (host.startsWith("[") && host.endsWith("]")) {
            host = host.substring(1, host.length() - 1);
        }
        return port > 0 && port <= 65535 && InetAddresses.isInetAddress(host);
    }

    private static PhoneForward tryOpen(Command command, String exe, boolean harmony, String address,
                                        BooleanSupplier cancelled) {
        if (exe == null || cancelled.getAsBoolean() || Thread.currentThread().isInterrupted()) {
            return null;
        }

        String target = address;
        if (address != null) {
            String result = command.run(exe, harmony ? "tconn" : "connect", address);
            if (result == null || !(harmony
                    ? result.matches("(?i)(?:\\[Info\\]\\s*)?(Connect OK|Target is connected, repeat ope?ration)\\.?")
                    : result.equals("connected to " + address) || result.equals("already connected to " + address))) {
                return null;
            }
        } else {
            target = harmony ? command.run(exe, "list", "targets") : command.run(exe, "get-serialno");
            if (target == null || !target.matches("[\\w.][\\w.:%-]*") || "unknown".equals(target)) {
                return null;
            }
        }

        if (cancelled.getAsBoolean()) {
            return null;
        }
        PhoneForward existing = new PhoneForward(command, exe, harmony, target, false);
        if (existing.listed()) {
            return existing;
        }
        if (cancelled.getAsBoolean()) {
            return null;
        }
        String result = harmony
                ? command.run(exe, "-t", target, "fport", TCP, TCP)
                : command.run(exe, "-s", target, "forward", "--no-rebind", TCP, TCP);
        if (result == null || !(harmony ? result.matches("(?i)Forwardport result:OK\\.?")
                : result.isEmpty() || result.equals(Integer.toString(PhoneSync.PORT)))) {
            return null;
        }
        return new PhoneForward(command, exe, harmony, target, true);
    }

    private boolean listed() {
        String rules = harmony ? command.run(executable, "fport", "ls")
                : command.run(executable, "forward", "--list");
        if (rules != null) {
            for (String line : rules.split("\\r?\\n")) {
                String[] fields = line.trim().split("\\s+");
                if (fields.length == (harmony ? 4 : 3) && target.equals(fields[0])
                        && TCP.equals(fields[1]) && TCP.equals(fields[2])
                        && (!harmony || "[Forward]".equals(fields[3]))) {
                    return true;
                }
            }
        }
        return false;
    }

    void remove() {
        if (owned && listed()) {
            if (harmony) {
                command.run(executable, "-t", target, "fport", "rm", TCP, TCP);
            } else {
                command.run(executable, "-s", target, "forward", "--remove", TCP);
            }
        }
    }

    static String run(long timeoutMs, String... args) {
        Process process = null;
        try {
            process = new ProcessBuilder(args).redirectErrorStream(true).start();
            process.getOutputStream().close();
            final InputStream output = process.getInputStream();
            // Drain concurrently so a full pipe cannot block waitFor. Also bound the wait
            // for EOF in case a background daemon inherited the pipe.
            FutureTask<String> read = new FutureTask<>(() -> {
                try (InputStream in = output) {
                    byte[] bytes = new byte[16384];
                    int size = 0;
                    while (size < bytes.length) {
                        int n = in.read(bytes, size, bytes.length - size);
                        if (n < 0) {
                            return new String(bytes, 0, size, StandardCharsets.UTF_8)
                                    .replaceAll("(?m)^\\* daemon (?:not running[^\\r\\n]*|started successfully[ *]*)$", "").trim();
                        }
                        size += n;
                    }
                    return null;
                }
            });
            Thread reader = new Thread(read, "novoline-phone-output");
            reader.setDaemon(true);
            reader.start();
            if (process.waitFor(timeoutMs, TimeUnit.MILLISECONDS) && process.exitValue() == 0) {
                return read.get(500, TimeUnit.MILLISECONDS);
            }
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
        } catch (IOException | ExecutionException | TimeoutException | SecurityException unavailable) {
            // An absent/failed tool must leave the HUD on the PC.
        } finally {
            if (process != null) {
                if (process.isAlive()) {
                    process.destroyForcibly();
                    try {
                        process.waitFor(500, TimeUnit.MILLISECONDS);
                    } catch (InterruptedException interrupted) {
                        Thread.currentThread().interrupt();
                    }
                }
                try {
                    process.getInputStream().close();
                } catch (IOException ignored) {
                }
            }
        }
        return null;
    }

    /**
     * Finds the tool on PATH first, then in the usual Android/HarmonyOS install
     * locations (people rarely put hdc/adb on PATH).
     */
    private static String resolveTool(String tool) {
        final boolean windows = System.getProperty("os.name", "").toLowerCase(Locale.ROOT)
                .startsWith("windows");
        final String exe = windows ? tool + ".exe" : tool;

        // 1) PATH
        final String path = System.getenv("PATH");

        if (path != null) {
            for (String entry : path.split(File.pathSeparator)) {
                String dir = unquote(entry);
                if (dir.isEmpty()) {
                    continue;
                }

                final File candidate = new File(dir, exe);

                if (candidate.isFile()) {
                    return candidate.getAbsolutePath();
                }
            }
        }

        // 2) common install locations
        final String localAppData = System.getenv("LOCALAPPDATA");
        final String userProfile = System.getenv("USERPROFILE");
        final List<String> candidates = new ArrayList<>();

        if (windows) {
            final String[] envs = { "ANDROID_HOME", "ANDROID_SDK_ROOT", "HARMONY_HOME",
                    "DEVECO_SDK_HOME" };

            for (String env : envs) {
                final String root = unquote(System.getenv(env));

                if (!root.isEmpty()) {
                    candidates.add(new File(root, "platform-tools/" + exe).getPath());
                    candidates.add(new File(root, "toolchains/" + exe).getPath());
                    candidates.add(new File(root, exe).getPath());
                }
            }

            if (localAppData != null) {
                candidates.add(localAppData
                        + "\\Android\\Sdk\\platform-tools\\" + exe);
            }

            if (userProfile != null) {
                candidates.add(userProfile + "\\Desktop\\All\\hdc\\" + exe);
                candidates.add(userProfile + "\\AppData\\Local\\OpenHarmony\\Sdk\\"
                        + "\\toolchains\\" + exe);
            }

            candidates.add("C:\\Program Files\\Huawei\\DevEco Studio\\sdk\\default"
                    + "\\openharmony\\toolchains\\" + exe);
            candidates.add("C:\\Program Files (x86)\\HiSuite\\hwtools\\" + exe);
        }

        for (String candidate : candidates) {
            final File file = new File(candidate);

            if (file.isFile()) {
                return file.getAbsolutePath();
            }
        }
        return null;
    }

    private static String unquote(String path) {
        String value = path == null ? "" : path.trim();
        return value.length() >= 2 && value.startsWith("\"") && value.endsWith("\"")
                ? value.substring(1, value.length() - 1) : value;
    }
}
