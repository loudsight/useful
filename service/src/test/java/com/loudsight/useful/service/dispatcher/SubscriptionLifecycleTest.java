package com.loudsight.useful.service.dispatcher;

import com.loudsight.introspection.MetaRepository;
import com.loudsight.useful.service.publisher.TopicFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Unsubscribing is final and leaves nothing behind, and a request's reply subscription does not outlive it. */
public class SubscriptionLifecycleTest {

    private final SerialDispatcher dispatcher = new SerialDispatcher(new TopicFactory(MetaRepository.getInstance()));
    private final Topic<SubscriptionLifecycleTest, String, String> topic =
            new Topic<>(SubscriptionLifecycleTest.class, String.class, String.class);

    @AfterEach
    public void close() {
        dispatcher.close();
    }

    @Test
    public void aSubscriberThatUnsubscribesWhileHandlingAMessageReceivesNoMore() {
        var received = new ArrayList<String>();
        var handle = new AtomicReference<SubscriptionHandle<?, ?, ?>>();
        handle.set(dispatcher.subscribe(topic, payload -> {
            received.add(payload);
            handle.get().unsubscribe();
            return null;
        }));

        dispatcher.publish(topic, "first");
        dispatcher.publish(topic, "second");

        assertEquals(List.of("first"), received);
    }

    @Test
    public void unsubscribingRemovesTheTopic() {
        var handle = dispatcher.subscribe(topic, payload -> null);

        handle.unsubscribe();

        assertEquals(0, dispatcher.subscribedTopicCount());
    }

    @Test
    public void unsubscribingAReplacedSubscriptionKeepsItsReplacement() {
        var received = new ArrayList<String>();
        var replaced = dispatcher.subscribe(topic, payload -> null);
        dispatcher.subscribe(topic, payload -> {
            received.add(payload);
            return null;
        });

        replaced.unsubscribe();
        dispatcher.publish(topic, "hello");

        assertEquals(List.of("hello"), received);
    }

    @Test
    public void aRequestLeavesNoReplySubscription() {
        var replies = new ArrayList<String>();
        dispatcher.subscribe(topic, payload -> "re: " + payload);

        dispatcher.publishAsync(topic, "first", replies::add);
        dispatcher.publishAsync(topic, "second", replies::add);

        assertEquals(List.of("re: first", "re: second"), replies);
        assertEquals(1, dispatcher.subscribedTopicCount());
    }

    @Test
    public void aRequestWhoseSubscriberFailsLeavesNoReplySubscription() {
        dispatcher.subscribe(topic, payload -> {
            throw new IllegalStateException("no reply");
        });

        assertThrows(IllegalStateException.class, () -> dispatcher.publishAsync(topic, "hello", reply -> { }));

        assertEquals(1, dispatcher.subscribedTopicCount());
    }
}
