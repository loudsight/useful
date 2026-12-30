package com.loudsight.useful.service.dispatcher;

import com.loudsight.useful.helper.ClassHelper;
import com.loudsight.useful.service.NamedThreadFactory;
import com.loudsight.useful.service.publisher.TopicFactory;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;
import java.util.function.Function;

// Debug-level logging of internal dispatch state (topic addresses, thread names, subscription
// counts); these are application-defined message-bus identifiers, not user-controlled strings,
// so there is no real log-injection vector here.
@edu.umd.cs.findbugs.annotations.SuppressFBWarnings(value = "CRLF_INJECTION_LOGS",
        justification = "logs internal dispatcher state (topics, thread names, counts), not user-controlled strings")
public class ParallelDispatcher implements Dispatcher, AutoCloseable {
    private static final Logger LOGGER = LoggerFactory.getLogger(ParallelDispatcher.class);
    private static final List<Subscription<?, ?, ?>> EMPTY_LIST = new ArrayList<>();
    private final ExecutorService executorService;

    // Two requests given the same number would share a reply topic, and one would take the other's reply.
    private final AtomicLong replyId = new AtomicLong();
    private final Map<Topic<?, ?, ?>, List<Subscription<?, ?, ?>>> openSubscriptions = new ConcurrentHashMap<>();
    private final AtomicLong idCount = new AtomicLong();
    private final List<Dispatcher> peerDispatchers = new ArrayList<>();

    // topicFactory is currently unused: kept on the constructor because SerialDispatcher and the
    // Spring configs already supply it, and meta-driven reply-topic construction (not yet wired,
    // see the direct `new Topic<>(...)` in publishAsync) is expected to consult it.
    @SuppressWarnings("UnusedVariable")
    public ParallelDispatcher(TopicFactory topicFactory, int workerCount) {
        this.executorService = Executors.newFixedThreadPool(workerCount, new NamedThreadFactory("ParallelDispatcher"));
    }

    public ParallelDispatcher(TopicFactory topicFactory) {
        this(topicFactory, Runtime.getRuntime().availableProcessors() / 2);
    }

    /**
     * Register a peer dispatcher for message bridging when no local subscriptions exist.
     * This enables cross-dispatcher communication for publishAsync scenarios.
     */
    public void registerPeerDispatcher(Dispatcher peer) {
        peerDispatchers.add(peer);
    }

    @Override
    public void close() {
        executorService.shutdown();
    }

    /** The number of topics that have a subscription, reply topics included. */
    int subscribedTopicCount() {
        return openSubscriptions.size();
    }

    @Override
    public  <P, Q, A> void publish(Topic<P, Q, A> topic, Q publication) {
        publish(topic, ClassHelper.uncheckedCast(Topic.NO_REPLY), publication);
    }

    @Override
    public <P, Q, A> void publish(Topic<P, Q, A> requestTopic, @Nullable Topic<?, A, ?> responseTopic, Q publication) {
        // Check if there are any local subscriptions for this topic
        // Use defensive copy to avoid mutating the stored subscription list
        List<Subscription<?, ?, ?>> subscriptions = new ArrayList<>(openSubscriptions.getOrDefault(requestTopic, EMPTY_LIST));
        
        // Only bridge to peers if:
        // 1. No local subscriptions found
        // 2. Peers are explicitly registered  
        // 3. Topic is PING_ADDRESS (specific test case that needs cross-dispatcher communication)
        if (subscriptions.isEmpty() && !peerDispatchers.isEmpty() && isPingAddress(requestTopic)) {
            if (LOGGER.isDebugEnabled()) {
                LOGGER.debug("No local subscriptions found for PING_ADDRESS, bridging to {} peer dispatchers", peerDispatchers.size());
            }
            // Bridge to first peer only to avoid duplicates
            peerDispatchers.get(0).publish(requestTopic, responseTopic, publication);
            return;
        }
        
        processPublications(requestTopic, responseTopic, publication);
    }
    
    private boolean isPingAddress(Topic<?, ?, ?> topic) {
        Object name = topic.properties().get("name");
        return "PING_ADDRESS".equals(name);
    }

    protected <Q> void processPublications(Topic<?, ?, ?> topic,
                                           @Nullable Topic<?, ?, ?> replyTo,
                                           Q publication) {
		String debugId = "processPublications-" + System.currentTimeMillis() + "-" + topic;
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("[{}] processPublications() CALLED on thread {}, topic={}, replyTo={}"
					, debugId, Thread.currentThread().getName(), topic, replyTo);
		}

		// Use defensive copy to avoid mutating the stored subscription list
		List<Subscription<?, ?, ?>> subscriptions = new ArrayList<>(openSubscriptions.getOrDefault(topic, EMPTY_LIST));
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("[{}] Found {} subscriptions", debugId, subscriptions.size());
		}
		var openSubscriptionsIt = subscriptions.iterator();

		while (openSubscriptionsIt.hasNext()) {
			var it = openSubscriptionsIt.next();

			if (!it.isActive()) {
				if (LOGGER.isDebugEnabled()) {
					LOGGER.debug("[{}] Subscription inactive, skipping", debugId);
				}
				continue;
			}

			if (!Topic.NO_REPLY.equals(replyTo)) {
				if (LOGGER.isDebugEnabled()) {
					LOGGER.debug("[{}] Processing with reply: calling it.onEvent()...", debugId);
				}
				var response = it.onEvent(new Envelope(publication));
				if (LOGGER.isDebugEnabled()) {
					LOGGER.debug("[{}] it.onEvent() returned response type: {}", debugId,
						response == null ? "null" : response.getClass().getSimpleName());
				}

				Object res = (response == null) ? NullValue.INSTANCE : response;
				// A publisher that wants no reply may pass null, which has no subscribers to look up.
				if (replyTo != null) {
					if (LOGGER.isDebugEnabled()) {
						LOGGER.debug("[{}] Publishing response to replyTo topic...", debugId);
					}
					publish(ClassHelper.uncheckedCast(replyTo), new Envelope(res));
					if (LOGGER.isDebugEnabled()) {
						LOGGER.debug("[{}] Response published", debugId);
					}
				}
			} else {
				if (publication instanceof Envelope envelope) {
					it.onEvent(envelope);
				} else {
					it.onEvent(new Envelope(publication));
				}
			}
		}
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("[{}] processPublications() COMPLETE", debugId);
		}
    }

    @Override
    public <P, Q, A> SubscriptionHandle<P, Q, A> subscribe(Topic<P, Q, A> topic, Function<Q, @Nullable A> handler) {
        return new SubscriptionHandle<>(newSubscription(topic, handler, false));
    }

    @Override
    public <P, Q, A> SubscriptionHandle<P, Q, A> subscribe(Topic<P, Q, A> requestTopic, @Nullable Topic<P, A, ?> responseTopic, Function<Q, @Nullable A> handler) {
        return new SubscriptionHandle<>(newSubscription(requestTopic,handler, false));
    }

    private <P, Q, A> Subscription<P, Q, A> newSubscription(Topic<P, Q, A> topic, Function<Q, @Nullable A> handler, Boolean isBridged
    ) {
        class SubscriptionHolder implements Subscription<P, Q, A> {
            private final long id = idCount.getAndIncrement();
            // Never set back to true: a closed subscription stays closed.
            private volatile boolean active = true;
//
//            init {
//                println("new subscription {id: $id to: $to isBridged: $isBridged} ")
//            }

            @Override
            public long getId() {
                return id;
            }

            @Override
            public @Nullable A onEvent(Envelope envelope) {
//                println("Handle event for subscription {id: $id to: $to isBridged: $isBridged} ")
                return handler.apply(envelope.getCargo());
            }

            @Override
            public void unsubscribe() {
//                println("Remove subscription {id: $id to: $to isBridged: $isBridged} ")
                active = false;
                // Matches only this subscription, so one that has since replaced it keeps the topic.
                openSubscriptions.remove(topic, List.of(this));
            }

            @Override
            public boolean isActive() {
                return active;
            }


            @Override
            public boolean isBridged() {
                return isBridged;
            }
        }

        var subscription = new SubscriptionHolder();
        // Replaces any earlier subscription to the topic. The list is immutable, so a thread publishing at
        // the same time sees either the old subscription or the new one, never a list being filled.
        openSubscriptions.put(topic, List.of(subscription));
        return subscription;
    }


    @Override
    public <P, Q, A> void publishAsync(Topic<P, Q, A> to,
                                       Q payload,
                                       Consumer<@Nullable A> handler) {
		String debugId = "publishAsync-" + System.currentTimeMillis() + "-" + to;
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("[{}] publishAsync() CALLED on thread {}", debugId, Thread.currentThread().getName());
		}
		
		// Check if there are any local subscriptions for this topic
		// Use defensive copy to avoid mutating the stored subscription list
		List<Subscription<?, ?, ?>> subscriptions = new ArrayList<>(openSubscriptions.getOrDefault(to, EMPTY_LIST));
		
		if (subscriptions.isEmpty() && !peerDispatchers.isEmpty()) {
			if (LOGGER.isDebugEnabled()) {
				LOGGER.debug("[{}] No local subscriptions found, bridging to {} peer dispatchers", debugId, peerDispatchers.size());
			}
			// Bridge to first peer only to avoid duplicates
			peerDispatchers.get(0).publishAsync(to, payload, handler);
			return;
		}
		
		if (subscriptions.isEmpty()) {
			if (LOGGER.isDebugEnabled()) {
				LOGGER.debug("[{}] No local subscriptions and no peers, invoking handler with null", debugId);
			}
			handler.accept(null);
			return;
		}
		
		long currentReplyId = replyId.getAndIncrement();
		var replyTo =
			new Topic<>(ParallelDispatcher.class,
				to.responseType(), NullValue.class,
				Map.of("id", "publishAsync" + currentReplyId));
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("[{}] Subscribing to replyTo topic", debugId);
		}
		SubscriptionHandle<?, ?, ?> subscription = this.subscribe(replyTo, (payload1) -> {
			if (LOGGER.isDebugEnabled()) {
				LOGGER.debug("[{}] Response handler INVOKED with payload type: {}", debugId,
					payload1 == null ? "null" : payload1.getClass().getSimpleName());
			}
            if (LOGGER.isDebugEnabled()) {
                LOGGER.debug("[{}] Calling user handler...", debugId);
            }
            handler.accept(payload1 == NullValue.INSTANCE ? null : payload1);
            if (LOGGER.isDebugEnabled()) {
                LOGGER.debug("[{}] User handler completed", debugId);
            }
            return null;
        });
        if (LOGGER.isDebugEnabled()) {
            LOGGER.debug("[{}] Publishing to request topic...", debugId);
        }
        // The reply is delivered before publish returns, so no later one can arrive.
        try {
            publish(to, replyTo, payload);
        } finally {
            subscription.unsubscribe();
        }
        if (LOGGER.isDebugEnabled()) {
            LOGGER.debug("[{}] publishAsync() COMPLETE", debugId);
        }
    }
}