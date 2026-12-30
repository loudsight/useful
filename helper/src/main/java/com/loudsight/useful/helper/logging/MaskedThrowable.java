package com.loudsight.useful.helper.logging;

import java.util.ArrayDeque;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Objects;

import org.jspecify.annotations.Nullable;

/**
 * Stand-in that is logged instead of a throwable whose messages, causes or suppressed throwables hold an email
 * address. It keeps the original class name, stack traces, causes and suppressed throwables. The original is not
 * modified, so code that catches or rethrows it is unaffected.
 */
final class MaskedThrowable extends Exception {

    private static final long serialVersionUID = 1L;

    private MaskedThrowable(Throwable original) {
        super(describe(original));
        setStackTrace(original.getStackTrace());
    }

    /**
     * Mask a throwable for logging.
     *
     * @param original the throwable about to be logged, may be null
     * @return {@code original} itself when nothing in it needs masking, otherwise a masked stand-in
     */
    static @Nullable Throwable mask(@Nullable Throwable original) {
        if (original == null) {
            return null;
        }
        var pending = new ArrayDeque<Throwable>();
        var seen = Collections.newSetFromMap(new IdentityHashMap<Throwable, Boolean>());
        pending.add(original);
        seen.add(original);
        boolean needsMasking = false;
        while (!pending.isEmpty()) {
            Throwable next = pending.remove();
            String message = next.getMessage();
            needsMasking |= message != null && !message.equals(EmailMask.mask(message));
            Throwable cause = next.getCause();
            if (cause != null && seen.add(cause)) {
                pending.add(cause);
            }
            for (Throwable suppressed : next.getSuppressed()) {
                if (seen.add(suppressed)) {
                    pending.add(suppressed);
                }
            }
        }
        if (!needsMasking) {
            return original;
        }
        var standIns = new IdentityHashMap<Throwable, MaskedThrowable>();
        for (Throwable each : seen) {
            standIns.put(each, new MaskedThrowable(each));
        }
        standIns.forEach((source, standIn) -> {
            Throwable cause = source.getCause();
            if (cause != null) {
                standIn.initCause(standIns.get(cause));
            }
            for (Throwable suppressed : source.getSuppressed()) {
                standIn.addSuppressed(standIns.get(suppressed));
            }
        });
        return Objects.requireNonNull(standIns.get(original));
    }

    private static String describe(Throwable original) {
        String name = original.getClass().getName();
        String message = original.getMessage();
        return message == null ? name : name + ": " + EmailMask.mask(message);
    }

    /** The stack trace is copied from the original, so capturing one here would be wasted work. */
    @Override
    public synchronized Throwable fillInStackTrace() {
        return this;
    }
}
