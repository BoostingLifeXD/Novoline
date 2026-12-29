import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Iterator;
import java.util.stream.Stream;

/**
 * Recomputes the stack map frames of every .class under the given directory.
 *
 * ProGuard can compute wrong common super classes for multi-catch handlers
 * (it turns a catch of {@code IllegalBlockSizeException | BadPaddingException}
 * into {@code java/lang/Object}), which makes the JVM reject the class with
 * "Bad type on operand stack". ASM's frame computation uses the real class
 * hierarchy and produces the correct {@code GeneralSecurityException} frame.
 */
public final class RecomputeFrames {

    public static void main(String[] args) throws Exception {
        if (args.length < 1) {
            System.out.println("usage: RecomputeFrames <class-dir>");
            return;
        }

        final Path root = Paths.get(args[0]);
        int count = 0;
        int failed = 0;

        try (Stream<Path> stream = Files.walk(root)) {
            final Iterator<Path> it = stream.iterator();

            while (it.hasNext()) {
                final Path p = it.next();

                if (!p.toString().endsWith(".class")) {
                    continue;
                }

                count++;

                try {
                    final byte[] in = Files.readAllBytes(p);
                    final ClassReader cr = new ClassReader(in);
                    // ClassWriter(COMPUTE_FRAMES) without the reader forces a full
                    // recomputation; SKIP_FRAMES makes sure the (wrong) frames from
                    // the input are not copied over.
                    final ClassWriter cw = new ClassWriter(ClassWriter.COMPUTE_FRAMES);
                    cr.accept(cw, ClassReader.SKIP_FRAMES);
                    Files.write(p, cw.toByteArray());
                } catch (Throwable ex) {
                    failed++;

                    if (failed <= 5) {
                        System.out.println("FAIL " + p + " : " + ex);
                    }
                }
            }
        }

        System.out.println("classes=" + count + " failed=" + failed);
        if (failed > 0) {
            System.exit(1);
        }
    }
}
