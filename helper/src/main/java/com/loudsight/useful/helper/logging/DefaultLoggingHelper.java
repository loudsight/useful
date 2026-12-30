package com.loudsight.useful.helper.logging;

import com.loudsight.useful.helper.JvmClassHelper;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.util.Locale;

/**
 * Default implementation of LoggingHelper using SLF4J.
 * Provides structured logging with support for calling class context.
 * Email addresses in messages, arguments and throwables are partially masked before they reach SLF4J.
 */
@edu.umd.cs.findbugs.annotations.SuppressFBWarnings(value = "CRLF_INJECTION_LOGS",
        justification = "generic SLF4J logging wrapper used repo-wide; params are opaque Object varargs from every caller, so trust/untrust triage belongs at each call site, not this shared utility")
public final class DefaultLoggingHelper implements LoggingHelper {

    private final Logger logger;
    private final Class<?> calledFrom;

    private DefaultLoggingHelper(Logger logger, Class<?> calledFrom) {
        this.logger = logger;
        this.calledFrom = calledFrom;
    }

    public static DefaultLoggingHelper wrap(String className) {
        return wrap(JvmClassHelper.classForName(className));
    }

    public static DefaultLoggingHelper wrap(Class<?> clazz) {
        var logger = LoggerFactory.getLogger(clazz);
        return new DefaultLoggingHelper(logger, clazz);
    }

    /**
     * Create a DefaultLoggingHelper with a named logger category.
     * Useful for routing logs to specific appenders (e.g., "commands" for command.log).
     * 
     * @param loggerName the SLF4J logger name
     * @param calledFrom the class context for log message decoration
     * @return a new DefaultLoggingHelper instance
     */
    public static DefaultLoggingHelper wrapByName(String loggerName, Class<?> calledFrom) {
        var logger = LoggerFactory.getLogger(loggerName);
        return new DefaultLoggingHelper(logger, calledFrom);
    }

    @Override
    public void logTrace(String log, @Nullable Object @Nullable ... params) {
        if (logger.isTraceEnabled()) {
            MaskedLine.emit(logger::trace, formatMessage(log), params);
        }
    }

    @Override
    public void logDebug(String log, @Nullable Object @Nullable ... params) {
        if (logger.isDebugEnabled()) {
            MaskedLine.emit(logger::debug, formatMessage(log), params);
        }
    }

    @Override
    public void logInfo(String log, @Nullable Object @Nullable ... params) {
        if (logger.isInfoEnabled()) {
            MaskedLine.emit(logger::info, formatMessage(log), params);
        }
    }

    @Override
    public void logWarn(String log, @Nullable Object @Nullable ... params) {
        if (logger.isWarnEnabled()) {
            MaskedLine.emit(logger::warn, formatMessage(log), params);
        }
    }

    @Override
    public void logError(String log, @Nullable Object @Nullable ... params) {
        if (logger.isErrorEnabled()) {
            MaskedLine.emit(logger::error, formatMessage(log), params);
        }
    }

    @Override
    public void logError(String log, @Nullable Throwable t) {
        if (logger.isErrorEnabled()) {
            String msg = EmailMask.mask(formatMessage(log));
            logger.error(msg, MaskedThrowable.mask(t));
        }
    }

    /**
     * Format message with calling class context if available.
     * @param log the log message
     * @return formatted message with [ClassName] prefix if calledFrom is set
     */
    private String formatMessage(String log) {
        if (calledFrom != null) {
            return String.format(Locale.ROOT, "[%s] %s", calledFrom.getSimpleName(), log);
        }
        return log;
    }
}
