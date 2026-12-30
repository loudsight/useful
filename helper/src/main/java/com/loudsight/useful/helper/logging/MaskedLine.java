package com.loudsight.useful.helper.logging;

import org.jspecify.annotations.Nullable;
import org.slf4j.helpers.MessageFormatter;

import java.util.function.BiConsumer;

/**
 * Masks email addresses in a message pattern and its arguments on the way to SLF4J.
 *
 * <p>A line without an address keeps its pattern. Its arguments are rendered to text here, once, the same way SLF4J
 * would render them; nulls, numbers and booleans are passed on as they are. A line whose address is split between the
 * pattern and its arguments, or is part of the pattern, is handed on as one formatted, masked message.
 */
final class MaskedLine {

    private MaskedLine() {
    }

    /**
     * Mask the line and hand it to the sink.
     *
     * @param sink    receives the message pattern and arguments to log
     * @param pattern the message pattern
     * @param params  the arguments, optionally ending with a throwable
     */
    static void emit(BiConsumer<String, @Nullable Object @Nullable []> sink, String pattern,
                     @Nullable Object @Nullable ... params) {
        if (params == null || params.length == 0) {
            sink.accept(EmailMask.mask(pattern), params);
            return;
        }
        // As in SLF4J, a trailing throwable is logged with its stack trace rather than formatted into the message.
        @Nullable Throwable thrown = params[params.length - 1] instanceof Throwable last ? last : null;
        var values = new @Nullable Object[thrown == null ? params.length : params.length - 1];
        boolean hasAt = pattern != null && pattern.indexOf('@') >= 0;
        for (int i = 0; i < values.length; i++) {
            Object param = params[i];
            if (param == null || param instanceof Number || param instanceof Boolean) {
                values[i] = param;
            } else {
                String text = render(param);
                hasAt = hasAt || text.indexOf('@') >= 0;
                values[i] = EmailMask.mask(text);
            }
        }
        @Nullable Throwable maskedThrown = MaskedThrowable.mask(thrown);
        if (hasAt) {
            // An address can be split between the pattern and its arguments, so check the formatted line too.
            String line = MessageFormatter.arrayFormat(pattern, values).getMessage();
            String masked = EmailMask.mask(line);
            if (!masked.equals(line)) {
                sink.accept(masked, maskedThrown == null ? new Object[0] : new Object[]{maskedThrown});
                return;
            }
        }
        if (maskedThrown == null) {
            sink.accept(pattern, values);
            return;
        }
        var withThrown = new @Nullable Object[values.length + 1];
        System.arraycopy(values, 0, withThrown, 0, values.length);
        withThrown[values.length] = maskedThrown;
        sink.accept(pattern, withThrown);
    }

    private static String render(Object param) {
        if (param instanceof String text) {
            return text;
        }
        // The trailing null stops SLF4J from treating a throwable argument as the line's throwable.
        return MessageFormatter.arrayFormat("{}", new Object[]{param, null}).getMessage();
    }
}
