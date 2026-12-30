package com.loudsight.useful.service.dispatcher;

import com.loudsight.introspection.MetaRepository;
import com.loudsight.useful.service.publisher.TopicFactory;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** A null reply topic means that no reply is wanted: whatever the subscriber returns goes nowhere. */
public class NullReplyTopicTest {

    @Test
    public void aSubscriberThatReturnsAValueReceivesAMessagePublishedWithoutAReplyTopic() {
        assertEquals(List.of("hello"), receivedWhenTheSubscriberReturns("answer"));
    }

    @Test
    public void aSubscriberThatReturnsNothingReceivesAMessagePublishedWithoutAReplyTopic() {
        assertEquals(List.of("hello"), receivedWhenTheSubscriberReturns(null));
    }

    private static List<String> receivedWhenTheSubscriberReturns(@Nullable String answer) {
        var topic = new Topic<>(NullReplyTopicTest.class, String.class, String.class);
        var received = new ArrayList<String>();

        try (var dispatcher = new SerialDispatcher(new TopicFactory(MetaRepository.getInstance()))) {
            dispatcher.subscribe(topic, payload -> {
                received.add(payload);
                return answer;
            });
            dispatcher.publish(topic, null, "hello");
        }
        return received;
    }
}
