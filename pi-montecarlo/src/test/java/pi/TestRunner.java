package pi;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

/**
 * Tiny test runner. It automatically finds every class in package {@code pi} whose name ends with
 * {@code Test} (so new test files from other members need no registration) and runs every public method
 * whose name starts with {@code test}. Exit code 0 = all passed, 1 = at least one failure.
 * Run with {@code scripts/test.sh} (Windows: {@code scripts\test.bat}).
 */
public final class TestRunner {

    private TestRunner() {
    }

    public static void main(String[] args) throws Exception {
        List<Class<?>> suites = discoverSuites();
        if (suites.isEmpty()) {
            System.out.println("No test classes found.");
            System.exit(1);
        }
        int passed = 0;
        int failed = 0;
        for (Class<?> suite : suites) {
            System.out.println(suite.getSimpleName());
            Object instance = suite.getDeclaredConstructor().newInstance();
            Method[] methods = suite.getDeclaredMethods();
            Arrays.sort(methods, Comparator.comparing(Method::getName));
            for (Method method : methods) {
                if (!method.getName().startsWith("test") || method.getParameterCount() != 0) {
                    continue;
                }
                try {
                    method.invoke(instance);
                    passed++;
                    System.out.println("  PASS " + method.getName());
                } catch (InvocationTargetException e) {
                    failed++;
                    System.out.println("  FAIL " + method.getName() + " -> " + e.getCause());
                }
            }
        }
        System.out.println();
        System.out.println("Tests passed: " + passed + ", failed: " + failed);
        System.exit(failed == 0 ? 0 : 1);
    }

    private static List<Class<?>> discoverSuites() throws Exception {
        Path root = Paths.get(TestRunner.class.getProtectionDomain().getCodeSource().getLocation().toURI());
        List<Class<?>> suites = new ArrayList<>();
        try (Stream<Path> files = Files.list(root.resolve("pi"))) {
            List<String> names = new ArrayList<>();
            files.map(p -> p.getFileName().toString())
                    .filter(n -> n.endsWith("Test.class"))
                    .sorted()
                    .forEach(names::add);
            for (String file : names) {
                Class<?> type = Class.forName("pi." + file.substring(0, file.length() - ".class".length()));
                if (!Modifier.isAbstract(type.getModifiers()) && Modifier.isPublic(type.getModifiers())) {
                    suites.add(type);
                }
            }
        }
        return suites;
    }
}
