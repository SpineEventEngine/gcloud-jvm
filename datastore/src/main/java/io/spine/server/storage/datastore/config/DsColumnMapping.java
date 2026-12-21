/*
 * Copyright 2023, TeamDev. All rights reserved.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Redistribution and use in source and/or binary forms, with or without
 * modification, must retain the above copyright notice and the following
 * disclaimer.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS
 * "AS IS" AND ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT
 * LIMITED TO, THE IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR
 * A PARTICULAR PURPOSE ARE DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT
 * OWNER OR CONTRIBUTORS BE LIABLE FOR ANY DIRECT, INDIRECT, INCIDENTAL,
 * SPECIAL, EXEMPLARY, OR CONSEQUENTIAL DAMAGES (INCLUDING, BUT NOT
 * LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR SERVICES; LOSS OF USE,
 * DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER CAUSED AND ON ANY
 * THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT
 * (INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE
 * OF THIS SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.
 */

package io.spine.server.storage.datastore.config;

import com.google.cloud.datastore.Blob;
import com.google.cloud.datastore.BlobValue;
import com.google.cloud.datastore.BooleanValue;
import com.google.cloud.datastore.DoubleValue;
import com.google.cloud.datastore.LongValue;
import com.google.cloud.datastore.NullValue;
import com.google.cloud.datastore.StringValue;
import com.google.cloud.datastore.Value;
import com.google.common.collect.ImmutableMap;
import com.google.protobuf.ByteString;
import com.google.protobuf.Message;
import com.google.protobuf.Timestamp;
import com.google.protobuf.util.Timestamps;
import io.spine.annotation.SPI;
import io.spine.core.Version;
import io.spine.server.storage.AbstractColumnMapping;
import io.spine.server.storage.ColumnTypeMapping;
import io.spine.string.Stringifiers;

import java.util.HashMap;
import java.util.Map;

/**
 * The default Datastore column mapping.
 *
 * <p>All column values are stored as Datastore {@link Value}-s.
 *
 * <p>Users of the storage can extend this class to specify their own column mapping for the
 * selected types.
 */
public class DsColumnMapping extends AbstractColumnMapping<Value<?>> {

    private static final Map<Class<?>, ColumnTypeMapping<?, ? extends Value<?>>> defaults
            = ImmutableMap.of(Timestamp.class, ofTimestamp(),
                              Version.class, ofVersion());

    /**
     * {@inheritDoc}
     *
     * <p>Merges the default column mapping rules with those provided by SPI users.
     * In case there are duplicate mappings for some column type, the value provided
     * by SPI users is used.
     *
     * @apiNote This method is made {@code final}, as it is designed
     *         to use {@code ImmutableMap.Builder}, which does not allow to override values.
     *         Therefore, it is not possible for SPI users to provide their own mapping rules
     *         for types such as {@code Timestamp}, for which this class already has
     *         a default mapping. SPI users should override
     *         {@link #customMapping() DsColumnMapping.customMapping()} instead.
     */
    @Override
    protected final void
    setupCustomMapping(
            ImmutableMap.Builder<Class<?>, ColumnTypeMapping<?, ? extends Value<?>>> builder) {
        Map<Class<?>, ColumnTypeMapping<?, ? extends Value<?>>> merged = new HashMap<>();
        var custom = customMapping();
        merged.putAll(defaults);
        merged.putAll(custom);
        builder.putAll(merged);
    }

    /**
     * Returns the custom column mapping rules.
     *
     * <p>This method is designed for SPI users in order to be able to re-define
     * and-or append their custom mapping. As by default, {@code DsColumnMapping}
     * provides rules for {@link Timestamp} and {@link Version}, SPI users may
     * choose to either override these defaults by returning their own mapping for these types,
     * or supply even more mapping rules.
     *
     * <p>By default, this method returns an empty map.
     *
     * @return custom column mappings, per Java class of column
     */
    @SPI
    protected ImmutableMap<Class<?>, ColumnTypeMapping<?, ? extends Value<?>>> customMapping() {
        return ImmutableMap.of();
    }

    @Override
    protected ColumnTypeMapping<String, StringValue> ofString() {
        return StringValue::of;
    }

    @Override
    protected ColumnTypeMapping<Integer, LongValue> ofInteger() {
        return LongValue::of;
    }

    @Override
    protected ColumnTypeMapping<Long, LongValue> ofLong() {
        return LongValue::of;
    }

    @Override
    protected ColumnTypeMapping<Float, DoubleValue> ofFloat() {
        return DoubleValue::of;
    }

    @Override
    protected ColumnTypeMapping<Double, DoubleValue> ofDouble() {
        return DoubleValue::of;
    }

    @Override
    protected ColumnTypeMapping<Boolean, BooleanValue> ofBoolean() {
        return BooleanValue::of;
    }

    @Override
    protected ColumnTypeMapping<ByteString, BlobValue> ofByteString() {
        return bytes -> {
            var blob = Blob.copyFrom(bytes.asReadOnlyByteBuffer());
            return BlobValue.of(blob);
        };
    }

    @Override
    @SuppressWarnings("EnumOrdinal") /* The ordinal is used to store enum values in the database. */
    protected ColumnTypeMapping<Enum<?>, LongValue> ofEnum() {
        return anEnum -> LongValue.of(anEnum.ordinal());
    }

    @Override
    protected ColumnTypeMapping<Message, StringValue> ofMessage() {
        return msg -> {
            var str = Stringifiers.toString(msg);
            return StringValue.of(str);
        };
    }

    @Override
    public ColumnTypeMapping<?, ? extends Value<?>> ofNull() {
        return o -> NullValue.of();
    }

    /**
     * Returns the default mapping from {@link Timestamp} to {@link LongValue}.
     *
     * <p>The stored value is the number of nanoseconds since the Unix epoch. It keeps the full
     * precision of a {@code Timestamp}, unlike Datastore date-time values, which keep
     * only microseconds.
     *
     * <p>An {@code int64} value holds the time from 1677-09-21 to 2262-04-11. Storing a time
     * out of this range fails with an {@code ArithmeticException}. An application that stores
     * such times in its own columns may map {@code Timestamp}s differently;
     * see {@link #customMapping()}.
     *
     * <p>The records that the framework stores for its own needs, such as events and inbox
     * messages, always use this mapping.
     */
    @SuppressWarnings({
            "UnnecessaryLambda" /* For brevity.*/,
            "WeakerAccess" /* To allow access for SPI users. */})
    protected static ColumnTypeMapping<Timestamp, LongValue> ofTimestamp() {
        return timestamp -> LongValue.of(Timestamps.toNanos(timestamp));
    }

    /**
     * Returns the default mapping from {@link Version} to {@link LongValue}.
     */
    @SuppressWarnings({
            "UnnecessaryLambda" /* For brevity.*/,
            "WeakerAccess" /* To allow access for SPI users. */})
    protected static ColumnTypeMapping<Version, LongValue> ofVersion() {
        return version -> LongValue.of(version.getNumber());
    }
}
