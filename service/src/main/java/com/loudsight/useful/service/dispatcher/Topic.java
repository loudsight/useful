package com.loudsight.useful.service.dispatcher;

import com.loudsight.introspection.annotation.Introspect;
import org.jspecify.annotations.Nullable;

import java.util.Collections;
import java.util.Map;

@Introspect(clazz = Topic.class)
public record Topic<P, I, O/* extends Response*/>(
        Class<P> publisher,
        Class<I> requestType,
        Class<O> responseType,
        Map<String, Object> properties) {

    public Topic {
        // Defensive immutable copy: properties() is otherwise a live view of caller-supplied
        // state, and Topic instances are used as map keys / wire messages that must not change.
        properties = properties == null ? Map.of() : Map.copyOf(properties);
    }

    public static final Topic<?, ?, ?> NO_REPLY = new Topic<>(Void.class, Void.class, Void.class, Collections.emptyMap());
    public static final Topic<Object, Object, Object> WILDCARD_ADDRESS = new Topic<>(Object.class, Object.class, Object.class);

    public Topic(Class<P> publisherClass, Class<I> requestType, Class<O> responseType) {
        this(
                publisherClass,
                requestType,
                responseType,
                Collections.emptyMap());
    }

    // TODO - Should equality should be based on assignability???

//    public static Map<Object, Object> zip(Object... elements) {
//        var map = new HashMap<>();
//        for (int i = 0; i < elements.length/2; i+=2) {
//            map.put(elements[i], elements[i + 1]);
//        }
//        return map;
//    }

    public @Nullable Object getProperty(String key) {
        return properties.get(key);
    }
}
