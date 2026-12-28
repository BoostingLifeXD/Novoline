package cc.novoline.auth;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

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

        raw.append("cpu:").append(String.valueOf(System.getenv("PROCESSOR_IDENTIFIER")))
                .append("|cores:").append(String.valueOf(System.getenv("NUMBER_OF_PROCESSORS")))
                .append("|name:").append(String.valueOf(System.getenv("COMPUTERNAME")))
                .append("|os:").append(System.getProperty("os.name", "")).append('/')
                .append(System.getProperty("os.arch", ""))
                .append("|user:").append(System.getProperty("user.name", ""));

        cached = sha256(raw.toString());
        return cached;
    }

    /** Reads the Windows MachineGuid via {@code reg query}; null elsewhere/failure. */
    private static String machineGuid() {
        if (!System.getProperty("os.name", "").toLowerCase().contains("win")) {
            return null;
        }

        try {
            final Process process = new ProcessBuilder(
                    "reg", "query", "HKLM\\SOFTWARE\\Microsoft\\Cryptography", "/v", "MachineGuid")
                    .redirectErrorStream(true)
                    .start();

            final StringBuilder output = new StringBuilder();

            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    output.append(line).append('\n');
                }
            }

            process.waitFor();

            for (String line : output.toString().split("\\R")) {
                final String trimmed = line.trim();

                if (trimmed.toLowerCase().startsWith("machineguid")) {
                    final String[] parts = trimmed.split("\\s+");
                    if (parts.length >= 3) {
                        return parts[parts.length - 1];
                    }
                }
            }
        } catch (Exception ignored) {
            // fall through to the fallback fingerprint
        }

        return null;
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
