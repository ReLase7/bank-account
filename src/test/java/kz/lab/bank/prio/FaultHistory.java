package kz.lab.bank.prio;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.Properties;

/**
 * Fault-detection history of tests (variant 10 prioritisation criterion).
 * Score of a test = faults it found in previous builds + mutants it killed in PIT.
 * Data file: src/test/resources/fault-history.properties  (key: Class#method, value: score).
 */
final class FaultHistory {
    private static final Properties SCORES = load();

    private FaultHistory() {
    }

    static int score(String className, String method) {
        String simple = className.substring(className.lastIndexOf('.') + 1);
        return Integer.parseInt(SCORES.getProperty(simple + "#" + method, "0").trim());
    }

    static int classScore(String className) {
        String simple = className.substring(className.lastIndexOf('.') + 1);
        return SCORES.stringPropertyNames().stream()
                .filter(k -> k.startsWith(simple + "#"))
                .mapToInt(k -> Integer.parseInt(SCORES.getProperty(k).trim()))
                .max().orElse(0);
    }

    private static Properties load() {
        Properties p = new Properties();
        try (InputStream in = FaultHistory.class.getResourceAsStream("/fault-history.properties")) {
            if (in != null) {
                p.load(in);
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return p;
    }
}
