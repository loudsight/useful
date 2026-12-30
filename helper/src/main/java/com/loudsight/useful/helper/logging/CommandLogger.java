package com.loudsight.useful.helper.logging;

import org.jspecify.annotations.Nullable;

/**
 * Interface for command execution logging.
 * Provides standard log level methods compatible with LoggingHelper.
 * 
 * Implementations route logs to command-specific appenders
 * (e.g., command.log) while maintaining full SLF4J integration.
 */
public interface CommandLogger {
    
    void logTrace(String log, @Nullable Object @Nullable ... params);
    
    void logDebug(String log, @Nullable Object @Nullable ... params);
    
    void logInfo(String log, @Nullable Object @Nullable ... params);
    
    void logWarn(String log, @Nullable Object @Nullable ... params);
    
    void logError(String log, @Nullable Object @Nullable ... params);
    
    void logError(String log, @Nullable Throwable t);
    
    /**
     * No-op implementation for use as default when command logging is disabled.
     */
    CommandLogger NO_OP = new CommandLogger() {
        @Override
        public void logTrace(String log, @Nullable Object @Nullable ... params) {
            // No-op.
        }

        @Override
        public void logDebug(String log, @Nullable Object @Nullable ... params) {
            // No-op.
        }

        @Override
        public void logInfo(String log, @Nullable Object @Nullable ... params) {
            // No-op.
        }

        @Override
        public void logWarn(String log, @Nullable Object @Nullable ... params) {
            // No-op.
        }

        @Override
        public void logError(String log, @Nullable Object @Nullable ... params) {
            // No-op.
        }

        @Override
        public void logError(String log, @Nullable Throwable t) {
            // No-op.
        }
    };
}
