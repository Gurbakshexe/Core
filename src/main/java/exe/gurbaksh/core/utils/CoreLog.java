package exe.gurbaksh.core.utils;

import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Central diagnostics for errors that are handled but must not disappear silently.
 *
 * <p>Warnings are rate limited per location and exception type so that a failure inside a
 * frequently executed code path cannot flood the console. This class only uses
 * {@link java.util.logging}, so it is safe to call from any thread.</p>
 */
public final class CoreLog {

    private static final Logger LOGGER = Logger.getLogger("Core");
    private static final long WINDOW_MILLIS = 60_000L;
    private static final int MAX_TRACKED = 512;
    private static final ConcurrentHashMap<String, Long> LAST_LOGGED = new ConcurrentHashMap<>();

    private CoreLog() {
    }

    /**
     * Logs an unexpected error with its stack trace. Never rate limited.
     *
     * @param source the class or feature that caught the error
     * @param error  the error
     */
    public static void error(String source, Throwable error) {
        LOGGER.log(Level.SEVERE, "[" + source + "] Unexpected error", error);
    }

    /**
     * Logs a handled error that indicates a real problem (I/O, SQL, unknown failures).
     * The same error from the same place is logged at most once per minute.
     *
     * @param source the class or feature that caught the error
     * @param error  the error
     */
    public static void warn(String source, Throwable error) {
        if (!shouldLog(source, error)) {
            return;
        }
        LOGGER.log(Level.WARNING, "[" + source + "] Handled error (repeats are suppressed for 60s)", error);
    }

    /**
     * Logs an expected failure (for example a number that could not be parsed) at debug level.
     *
     * @param source the class or feature that caught the error
     * @param error  the error
     */
    public static void debug(String source, Throwable error) {
        if (LOGGER.isLoggable(Level.FINE)) {
            LOGGER.log(Level.FINE, "[" + source + "] Ignored " + error.getClass().getSimpleName(), error);
        }
    }

    private static boolean shouldLog(String source, Throwable error) {
        StackTraceElement[] trace = error.getStackTrace();
        String key = source + '|' + error.getClass().getName() + '|' + (trace.length > 0 ? trace[0].toString() : "");
        long now = System.currentTimeMillis();
        if (LAST_LOGGED.size() >= MAX_TRACKED) {
            LAST_LOGGED.clear();
        }
        Long previous = LAST_LOGGED.put(key, now);
        return previous == null || now - previous >= WINDOW_MILLIS;
    }
}
