package com.loudsight.useful.service.dispatcher;

import com.loudsight.useful.helper.ClassHelper;
import com.loudsight.introspection.MetaRepository;
import com.loudsight.meta.fixtures.pojo.SimpleEntity;
import com.loudsight.meta.fixtures.pojo.SelfReferencingEntity;
import com.loudsight.useful.entity.permission.Subject;
import com.loudsight.useful.helper.logging.LoggingHelper;
import com.loudsight.useful.service.Listener;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.*;

import java.util.Map;
import java.util.Objects;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.assertEquals;

// The client/server Dispatcher instances returned by getClientDispatcher()/getServerDispatcher()
// are fixtures owned by the concrete subclass (e.g. SerialDispatcherTest's fields) and are reused
// across every @Test method in this class; closing them here would break subsequent tests.
@SuppressWarnings("PMD.CloseResource")
public abstract class DispatcherTest {
    private static final LoggingHelper logger = LoggingHelper.wrap(DispatcherTest.class);
    private static final Address CLIENT_ADDRESS = new Address("Test.from", "Q");
    private static final AtomicInteger id = new AtomicInteger();
    public static final Subject ANONYMOUS = Subject.getAnonymous();

    protected abstract MetaRepository getMetaRepository();

    protected abstract Dispatcher getClientDispatcher();

    protected <P, Q, A> void setupAddresses(Topic<P, Q, A> serverAddress, Address clientAddress) {
        // Override to register addresses; no-op by default.
    }

    protected Dispatcher getServerDispatcher() {
        return getClientDispatcher();
    }

    protected void doBeforeEach() {
        // Override for subclass-specific setup; no-op by default.
    }

    protected void doAfterEach() {
        // Override for subclass-specific teardown; no-op by default.
    }

    @BeforeEach
    public void beforeEach() {
        doBeforeEach();
    }

    @Test
    public void  testAsyncRequest() {

        var received = new Listener<SimpleEntity>();
        var replied = new Listener<SimpleEntity>();

        var sent = new SimpleEntity();
        sent.setId(123);
        Dispatcher clientDispatcher = getClientDispatcher();

        Function<SimpleEntity, @Nullable SimpleEntity> asyncHandler =
                (payload) -> {
                    received.accept(payload);

                    var reply = new SimpleEntity();
                    reply.setName("b");
                    reply.setId(payload.getId() + 123);

                    return reply;
                };

        Dispatcher serverDispatcher = getServerDispatcher();
        var serverAddress = new Topic<>(Object.class,
                SimpleEntity.class,
                SimpleEntity.class,
                Map.of("service", "persistence", "name", "PING_ADDRESS"));
        setupAddresses(serverAddress, CLIENT_ADDRESS);
        var subscription = serverDispatcher.subscribe(serverAddress, asyncHandler);

        clientDispatcher.publishAsync(serverAddress, sent, replied);

        var result = Objects.requireNonNull(received.getResult(10, TimeUnit.SECONDS));
        assertEquals(sent.getId(), result.getId());
        assertEquals(sent.getName(), result.getName());

        SimpleEntity reply = Objects.requireNonNull(replied.getResult(10, TimeUnit.SECONDS));
        assertEquals(sent.getId() + 123, reply.getId());
        assertEquals("b", reply.getName());
        subscription.unsubscribe();
    }

    @Test
    public void testPublishSubscribe() throws Exception {
        Dispatcher clientDispatcher = getClientDispatcher();
        Dispatcher serverDispatcher = getServerDispatcher();
        testPublishSubscribe(getMetaRepository(), clientDispatcher, serverDispatcher);
    }

    void testPublishSubscribe(MetaRepository clientMetaRepository,
                              Dispatcher clientDispatcher,
                              Dispatcher serverDispatcher) {
        // Loads and caches the entity meta as a side effect; the returned value is not needed here.
        clientMetaRepository.getMeta(SelfReferencingEntity.class);

        var sent = new SelfReferencingEntity(new SelfReferencingEntity(null));
        sent.setName("a");
        sent.setId(123);


        var reply = new SelfReferencingEntity(new SelfReferencingEntity(null));
        reply.setName("b");
        reply.setId(sent.getId() + 123);
        var received = new Listener<SelfReferencingEntity>();

        Function<SimpleEntity, @Nullable SimpleEntity> handler =
                (payload) -> {
            received.accept(ClassHelper.uncheckedCast(payload));
            return null;
        };
        var serverAddress = new Topic<>(
                Object.class,
                SimpleEntity.class,
                SimpleEntity.class,
                Map.of(
                        "service", "persistence",
                        "name", "PING_ADDRESS",
                        "scope", id.incrementAndGet()));
        setupAddresses(serverAddress, CLIENT_ADDRESS);
        var subscription = serverDispatcher.subscribe(serverAddress, handler);
        delay(500);
        clientDispatcher.publish(serverAddress, sent);

        var result = Objects.requireNonNull(received.getResult(10, TimeUnit.SECONDS));

        assertEquals(sent.getId(), result.getId());
        subscription.unsubscribe();
    }

    public static void delay(int period) {
        try {
            Thread.sleep(period);
        } catch (InterruptedException e) {
            logger.logError("Unexpected error", e);
        }
    }
}

