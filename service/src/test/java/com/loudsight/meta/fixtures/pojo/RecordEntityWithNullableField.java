package com.loudsight.meta.fixtures.pojo;

import com.loudsight.introspection.annotation.Id;
import com.loudsight.introspection.annotation.Introspect;
import org.jspecify.annotations.Nullable;

/**
 * Record entity with a String {@code @Id}, an embedded value-object field ({@code Amount}), and a
 * plain field that is legitimately null on some instances.
 * <p>
 * Reproduces the bug where a null field is correctly omitted from the Cypher write (graph
 * nodes have no way to store a "null" property) but then never restored as an explicit
 * {@code null} on read - so the field's key is simply absent from the materialized field
 * map. A record has only its canonical constructor (no no-arg fallback), which requires
 * every constructor parameter to be present as a key, so the missing key silently defeats
 * materialization into the typed object.
 */
@Introspect(clazz = RecordEntityWithNullableField.class)
public record RecordEntityWithNullableField(@Id String id,
                                             String requiredField,
                                             @Nullable String nullableField,
                                             Amount amount) {
}
