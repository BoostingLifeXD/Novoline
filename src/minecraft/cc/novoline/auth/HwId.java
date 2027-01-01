package cc.novoline.auth;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

/**
 * Client hardware fingerprint sent to the auth server during login, so that a
 * {@code (username, uid)} pair can be bound to the machine it was first used on.
 * <p>
 * The value is derived from stable machine data:
 * <ol>
 *   <li>Windows {@code MachineGuid} from the registry (most stable)</li>
 *   <li>fallback: processor identifier + core count + computer name + OS</li>
 * </ol>
 * and then hashed with SHA-256 so the raw machine data never leaves the client.
 */
public final class HwId {

    private static String cached;

    private HwId() {
        throw new UnsupportedOperationException();
    }

    /** @return a stable SHA-256 hex fingerprint of this machine. */
    public static synchronized String get() {
        if (cached != null) {
            return cached;
        }

        final StringBuilder raw = new StringBuilder();

        final String machineGuid = machineGuid();
        if (machineGuid != null && !machineGuid.isEmpty()) {
            raw.append("mg:").append(machineGuid).append('|');
        }

        raw.append("cpu:").append(environment("PROCESSOR_IDENTIFIER"))
                .append("|cores:").append(environment("NUMBER_OF_PROCESSORS"))
                .append("|name:").append(environment("COMPUTERNAME"))
                .append("|os:").append(property("os.name")).append('/')
                .append(property("os.arch"))
                .append("|user:").append(property("user.name"));

        cached = sha256(raw.toString());
        return cached;
    }

    /** Reads the Windows MachineGuid via {@code reg query}; null elsewhere/failure. */
    private static String machineGuid() {
        if (!property("os.name").toLowerCase(Locale.ROOT).startsWith("windows")) {
            return null;
        }

        try {
            final Process process = new ProcessBuilder(
                    "reg", "query", "HKLM\\SOFTWARE\\Microsoft\\Cryptography", "/v", "MachineGuid")
                    .redirectErrorStream(true)
                    .start();

            return readMachineGuid(process);
        } catch (Exception ignored) {
            return null;
        }
    }

    static String readMachineGuid(Process process) throws IOException {
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
            // A single registry value has small output. Reading before the timed wait can block on EOF.
            if (!process.waitFor(2, TimeUnit.SECONDS) || process.exitValue() != 0) {
                return null;
            }
            String line;
            while ((line = reader.readLine()) != null) {
                final String[] parts = line.trim().split("\\s+");
                if (parts.length == 3 && "MachineGuid".equalsIgnoreCase(parts[0])
                        && "REG_SZ".equalsIgnoreCase(parts[1])) {
                    return parts[2];
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            if (process.isAlive()) {
                process.destroyForcibly();
            }
        }
        return null;
    }

    private static String environment(String name) {
        try {
            final String value = System.getenv(name);
            return value == null ? "" : value;
        } catch (RuntimeException ignored) {
            return "";
        }
    }

    private static String property(String name) {
        try {
            final String value = System.getProperty(name);
            return value == null ? "" : value;
        } catch (RuntimeException ignored) {
            return "";
        }
    }

    private static String sha256(String input) {
        try {
            final MessageDigest digest = MessageDigest.getInstance("SHA-256");
            final byte[] bytes = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            final StringBuilder hex = new StringBuilder(bytes.length * 2);

            for (byte b : bytes) {
                hex.append(String.format("%02x", b));
            }

            return hex.toString();
        } catch (Exception e) {
            // SHA-256 always exists on a standard JRE
            return String.format("%032x", input.hashCode());
        }
    }
}
