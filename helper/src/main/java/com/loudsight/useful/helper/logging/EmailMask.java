package com.loudsight.useful.helper.logging;

/**
 * Partially masks email addresses, for example {@code john@example.com} becomes {@code j***@e***.com}.
 *
 * <p>This is a single hand-written scan rather than a regular expression, so its cost is linear in the length of the
 * text and there is no backtracking. Text without an {@code @} costs one {@link String#indexOf(int)} call.
 */
final class EmailMask {

    private static final String HIDDEN = "***";
    private static final String LOCAL_PUNCTUATION = "._%+-";

    private EmailMask() {
    }

    /**
     * Mask every email address in the text.
     *
     * @param text the text to mask, may be null
     * @return the same instance when there is nothing to mask, otherwise a masked copy
     */
    static String mask(String text) {
        if (text == null) {
            return null;
        }
        int at = text.indexOf('@');
        if (at < 0) {
            return text;
        }
        var out = new StringBuilder(text.length());
        int copied = 0;
        while (at >= 0) {
            int start = localStart(text, at, copied);
            int domainLimit = domainLimit(text, at + 1);
            int topLevelDot = topLevelDot(text, at + 1, domainLimit);
            if (start < at && topLevelDot >= 0) {
                int end = topLevelEnd(text, topLevelDot, domainLimit);
                out.append(text, copied, start)
                        .appendCodePoint(text.codePointAt(start))
                        .append(HIDDEN)
                        .append('@')
                        .appendCodePoint(text.codePointAt(at + 1))
                        .append(HIDDEN)
                        .append(text, topLevelDot, end);
                copied = end;
            }
            at = text.indexOf('@', Math.max(at + 1, copied));
        }
        if (copied == 0) {
            return text;
        }
        return out.append(text, copied, text.length()).toString();
    }

    /** Index where the local part ending at {@code at} starts, or {@code at} when there is none. */
    private static int localStart(String text, int at, int floor) {
        int start = at;
        while (start > floor) {
            int codePoint = text.codePointBefore(start);
            boolean apostropheInsideName = codePoint == '\'' && start - 1 > floor
                    && isNameCharacter(text.codePointBefore(start - 1));
            if (!isNameCharacter(codePoint) && LOCAL_PUNCTUATION.indexOf(codePoint) < 0 && !apostropheInsideName) {
                break;
            }
            start -= Character.charCount(codePoint);
        }
        while (start < at && !isNameCharacter(text.codePointAt(start))) {
            start += Character.charCount(text.codePointAt(start));
        }
        return start;
    }

    /** End of the run of characters starting at {@code from} that could belong to a domain. */
    private static int domainLimit(String text, int from) {
        int end = from;
        while (end < text.length()) {
            int codePoint = text.codePointAt(end);
            if (!isNameCharacter(codePoint) && codePoint != '.' && codePoint != '-') {
                break;
            }
            end += Character.charCount(codePoint);
        }
        return end;
    }

    /**
     * Index of the last dot in the domain that is followed by at least two letters, or -1. Requiring letters keeps
     * object identities and version numbers such as {@code name@1.2.3} as they are.
     */
    private static int topLevelDot(String text, int from, int limit) {
        if (from >= limit || !isNameCharacter(text.codePointAt(from))) {
            return -1;
        }
        for (int dot = limit - 3; dot > from; dot--) {
            if (text.charAt(dot) == '.' && Character.isLetter(text.charAt(dot + 1))
                    && Character.isLetter(text.charAt(dot + 2))) {
                return dot;
            }
        }
        return -1;
    }

    /** End of the label following the top level dot, without trailing punctuation. */
    private static int topLevelEnd(String text, int topLevelDot, int limit) {
        int end = topLevelDot + 1;
        while (end < limit && text.charAt(end) != '.') {
            end++;
        }
        while (text.charAt(end - 1) == '-') {
            end--;
        }
        return end;
    }

    private static boolean isNameCharacter(int codePoint) {
        int type = Character.getType(codePoint);
        return Character.isLetterOrDigit(codePoint)
                || type == Character.NON_SPACING_MARK
                || type == Character.COMBINING_SPACING_MARK;
    }
}
