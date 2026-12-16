package com.loudsight.useful.helper.logging;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.classic.spi.ThrowableProxy;
import ch.qos.logback.classic.spi.ThrowableProxyUtil;
import ch.qos.logback.core.read.ListAppender;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class EmailMaskingLoggingTest {
    private static final String ADDRESS = "john.doe@example.com";
    private static final String MASKED = "j***@e***.com";
    private static final String PREFIX = "[EmailMaskingLoggingTest] ";

    private final LoggingHelper helper = LoggingHelper.wrap(EmailMaskingLoggingTest.class);
    private final Logger logger = (Logger) LoggerFactory.getLogger(EmailMaskingLoggingTest.class);
    private final ListAppender<ILoggingEvent> appender = new ListAppender<>();
    private Level originalLevel;

    @BeforeEach
    public void captureLogs() {
        originalLevel = logger.getLevel();
        logger.setLevel(Level.TRACE);
        appender.start();
        logger.addAppender(appender);
    }

    @AfterEach
    public void releaseLogs() {
        logger.detachAppender(appender);
        appender.stop();
        logger.setLevel(originalLevel);
    }

    @Test
    public void masksAddressInMessageAtEveryLevel() {
        helper.logTrace("user " + ADDRESS);
        helper.logDebug("user " + ADDRESS);
        helper.logInfo("user " + ADDRESS);
        helper.logWarn("user " + ADDRESS);
        helper.logError("user " + ADDRESS);

        assertEquals(5, appender.list.size());
        for (var event : appender.list) {
            assertEquals(PREFIX + "user " + MASKED, event.getFormattedMessage());
        }
    }

    @Test
    public void masksAddressInArguments() {
        Object record = new Object() {
            @Override
            public String toString() {
                return "Account{email=" + ADDRESS + "}";
            }
        };

        helper.logInfo("a={} b={} c={} d={} n={}",
                ADDRESS, record, new String[]{ADDRESS}, Map.of("k", List.of(ADDRESS)), 7);

        assertEquals(PREFIX + "a=" + MASKED + " b=Account{email=" + MASKED + "} c=[" + MASKED + "] d={k=["
                + MASKED + "]} n=7", lastMessage());
        assertNoAddress();
    }

    @Test
    public void masksAddressAssembledFromPatternAndArguments() {
        helper.logInfo("to={}@example.com from=jane@{}", "john", "example.org");

        assertEquals(PREFIX + "to=" + MASKED + " from=j***@e***.org", lastMessage());
    }

    @Test
    public void keepsSurroundingTextAndPunctuation() {
        helper.logInfo("caller=john@example.com. email='john@example.com', <o'brien+tag@mail.example.co.uk>; "
                + "url=mailto:john@example.com?x=1");

        assertEquals(PREFIX + "caller=" + MASKED + ". email='" + MASKED + "', <o***@m***.uk>; url=mailto:"
                + MASKED + "?x=1", lastMessage());
    }

    @Test
    public void masksNonAsciiAddress() {
        helper.logInfo("user {}", "émile@über.example.com");

        assertEquals(PREFIX + "user é***@ü***.com", lastMessage());
    }

    @Test
    public void masksExceptionMessagesCausesAndSuppressed() {
        var root = new IllegalArgumentException("bad address " + ADDRESS);
        var failure = new IllegalStateException("no account for " + ADDRESS, root);
        failure.addSuppressed(new UnsupportedOperationException("also " + ADDRESS));

        helper.logError("lookup failed", failure);
        helper.logError("lookup failed for {}", ADDRESS, failure);
        helper.logWarn("lookup failed for {}", "someone", failure);

        assertEquals(3, appender.list.size());
        for (var event : appender.list) {
            String trace = ThrowableProxyUtil.asString(event.getThrowableProxy());
            assertFalse(trace.contains(ADDRESS), () -> "address was logged:\n" + trace);
            assertTrue(trace.contains("java.lang.IllegalStateException: no account for " + MASKED), trace);
            assertTrue(trace.contains("java.lang.IllegalArgumentException: bad address " + MASKED), trace);
            assertTrue(trace.contains("java.lang.UnsupportedOperationException: also " + MASKED), trace);
            assertTrue(trace.contains("masksExceptionMessagesCausesAndSuppressed"), trace);
        }
        assertEquals(PREFIX + "lookup failed for " + MASKED, appender.list.get(1).getFormattedMessage());
        assertEquals("no account for " + ADDRESS, failure.getMessage());
        assertSame(root, failure.getCause());
    }

    @Test
    public void masksAddressOnlyPresentInCause() {
        var failure = new IllegalStateException("outer", new IllegalArgumentException(ADDRESS));

        helper.logError("failed", failure);

        String trace = ThrowableProxyUtil.asString(appender.list.get(0).getThrowableProxy());
        assertFalse(trace.contains(ADDRESS), trace);
        assertTrue(trace.contains("java.lang.IllegalStateException: outer"), trace);
        assertTrue(trace.contains("java.lang.IllegalArgumentException: " + MASKED), trace);
    }

    @Test
    public void handlesCyclicCauses() {
        var first = new IllegalStateException("first " + ADDRESS);
        var second = new IllegalStateException("second", first);
        first.initCause(second);

        assertTimeoutPreemptively(Duration.ofSeconds(5), () -> helper.logError("cycle", first));

        String trace = ThrowableProxyUtil.asString(appender.list.get(0).getThrowableProxy());
        assertFalse(trace.contains(ADDRESS), trace);
        assertTrue(trace.contains("second"), trace);
    }

    @Test
    public void masksThrowableFormattedAsArgument() {
        helper.logInfo("cause={} id={}", new IllegalStateException(ADDRESS), 3);

        assertEquals(PREFIX + "cause=java.lang.IllegalStateException: " + MASKED + " id=3", lastMessage());
    }

    @Test
    public void masksNamedLogger() {
        var named = (Logger) LoggerFactory.getLogger("masking-named");
        named.addAppender(appender);
        try {
            LoggingHelper.wrapByName("masking-named", EmailMaskingLoggingTest.class).logError("u={}", ADDRESS);
        } finally {
            named.detachAppender(appender);
        }

        assertEquals(PREFIX + "u=" + MASKED, lastMessage());
    }

    @Test
    public void leavesLinesWithoutAddressAlone() {
        var failure = new IllegalStateException("plain failure");

        helper.logError("id={} flag={} name={} missing={}", 42, true, "plain", null, failure);

        var event = appender.list.get(0);
        assertEquals(PREFIX + "id={} flag={} name={} missing={}", event.getMessage());
        assertArrayEquals(new Object[]{42, true, "plain", null}, event.getArgumentArray());
        assertSame(failure, ((ThrowableProxy) event.getThrowableProxy()).getThrowable());
        assertEquals(PREFIX + "id=42 flag=true name=plain missing=null", event.getFormattedMessage());
    }

    @Test
    public void leavesNonAddressAtSignsAlone() {
        String text = "java.lang.Object@1a2b3c lib@1.2.3 @Override user@localhost a @ b.com " + MASKED;
        var failure = new IllegalStateException("handle@4f");

        helper.logError("v={}", text, failure);

        var event = appender.list.get(0);
        assertEquals(PREFIX + "v={}", event.getMessage());
        assertEquals(PREFIX + "v=" + text, event.getFormattedMessage());
        assertSame(failure, ((ThrowableProxy) event.getThrowableProxy()).getThrowable());
    }

    @Test
    public void toleratesNullMessageAndArguments() {
        helper.logInfo("none", (Object[]) null);
        helper.logError("no throwable", (Throwable) null);

        assertEquals(PREFIX + "none", appender.list.get(0).getFormattedMessage());
        assertEquals(PREFIX + "no throwable", appender.list.get(1).getFormattedMessage());
        assertNull(appender.list.get(1).getThrowableProxy());
    }

    @Test
    public void doesNotRenderArgumentsOfDisabledLevels() {
        logger.setLevel(Level.ERROR);
        var renders = new AtomicInteger();
        Object counting = new Object() {
            @Override
            public String toString() {
                renders.incrementAndGet();
                return ADDRESS;
            }
        };

        helper.logInfo("v={}", counting);

        assertEquals(0, renders.get());
        assertTrue(appender.list.isEmpty());
    }

    @Test
    public void staysLinearOnAdversarialInput() {
        int size = 200_000;
        List<String> inputs = List.of(
                "a".repeat(size) + "@",
                "@".repeat(size),
                "a@".repeat(size),
                "a@" + "b.".repeat(size) + "1",
                "a@" + ".".repeat(size),
                "a'".repeat(size) + "@b");

        assertTimeoutPreemptively(Duration.ofSeconds(5), () -> inputs.forEach(input -> helper.logInfo("v={}", input)));

        assertEquals(inputs.size(), appender.list.size());
    }

    private String lastMessage() {
        return appender.list.get(appender.list.size() - 1).getFormattedMessage();
    }

    private void assertNoAddress() {
        assertFalse(lastMessage().contains(ADDRESS), lastMessage());
    }
}
