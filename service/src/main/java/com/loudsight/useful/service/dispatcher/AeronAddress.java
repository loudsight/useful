package com.loudsight.useful.service.dispatcher;

import java.util.Objects;

/**
 * Where a {@link Topic} lives on Aeron: the channel and the stream ID on it.
 *
 * @param channel  Aeron channel URI
 * @param streamId Aeron stream ID
 */
public record AeronAddress(String channel, int streamId) {

    public AeronAddress {
        Objects.requireNonNull(channel, "channel");
    }
}
