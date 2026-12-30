package com.loudsight.useful.service.dispatcher;

import com.loudsight.introspection.MetaRepository;
import com.loudsight.useful.service.publisher.TopicFactory;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.IntConsumer;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** One dispatcher used from several threads at once. */
public class DispatcherConcurrencyTest {
    private static final int THREADS = 8;
    private static final int CALLS_PER_THREAD = 5_000;
    private static final int CALLS = THREADS * CALLS_PER_THREAD;

    @Test
    public void everyConcurrentRequestIsAnsweredOnceWithItsOwnReply()
            throws InterruptedException, ExecutionException, TimeoutException {
        var topic = topic("echo");
        var replies = new LinkedHashMap<String, List<String>>();
        for (int call = 0; call < CALLS; call++) {
            replies.put(Integer.toString(call), new CopyOnWriteArrayList<>());
        }

        try (var dispatcher = dispatcher()) {
            dispatcher.subscribe(topic, payload -> payload);
            concurrently(call -> {
                var payload = Integer.toString(call);
                var own = Objects.requireNonNull(replies.get(payload));
                dispatcher.publishAsync(topic, payload, reply -> own.add(Objects.requireNonNull(reply)));
            });
        }

        var wrong = replies.entrySet().stream()
                .filter(entry -> !List.of(entry.getKey()).equals(entry.getValue()))
                .map(entry -> entry.getKey() + " got " + entry.getValue())
                .toList();
        assertEquals(List.of(), wrong.stream().limit(10).toList(), wrong.size() + " requests were answered wrongly");
    }

    @Test
    public void aSubscriptionClosedWhileOthersAreBeingClosedReceivesNothing()
            throws InterruptedException, ExecutionException, TimeoutException {
        var received = new CopyOnWriteArrayList<String>();
        var topics = new ArrayList<Topic<DispatcherConcurrencyTest, String, String>>();
        var subscriptions = new ArrayList<SubscriptionHandle<?, ?, ?>>();

        try (var dispatcher = dispatcher()) {
            for (int call = 0; call < CALLS; call++) {
                var topic = topic(Integer.toString(call));
                topics.add(topic);
                subscriptions.add(dispatcher.subscribe(topic, payload -> {
                    received.add(payload);
                    return payload;
                }));
            }
            concurrently(call -> subscriptions.get(call).unsubscribe());
            for (int call = 0; call < CALLS; call++) {
                dispatcher.publish(topics.get(call), Integer.toString(call));
            }
        }

        assertEquals(List.of(), received.stream().limit(10).toList(), received.size() + " closed subscriptions ran");
    }

    private static SerialDispatcher dispatcher() {
        return new SerialDispatcher(new TopicFactory(MetaRepository.getInstance()));
    }

    private static Topic<DispatcherConcurrencyTest, String, String> topic(String id) {
        return new Topic<>(DispatcherConcurrencyTest.class, String.class, String.class, Map.of("id", id));
    }

    /** Runs {@code action} once for each call number, spread over {@link #THREADS} threads that start together. */
    private static void concurrently(IntConsumer action)
            throws InterruptedException, ExecutionException, TimeoutException {
        try (var pool = Executors.newFixedThreadPool(THREADS)) {
            var start = new CountDownLatch(THREADS);
            var callers = new ArrayList<Future<?>>();
            for (int thread = 0; thread < THREADS; thread++) {
                int first = thread * CALLS_PER_THREAD;
                callers.add(pool.submit(() -> {
                    start.countDown();
                    start.await();
                    for (int call = first; call < first + CALLS_PER_THREAD; call++) {
                        action.accept(call);
                    }
                    return null;
                }));
            }
            for (var caller : callers) {
                caller.get(60, TimeUnit.SECONDS);
            }
        }
    }
}
