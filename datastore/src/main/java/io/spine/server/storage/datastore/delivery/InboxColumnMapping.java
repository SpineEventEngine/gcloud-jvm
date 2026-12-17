/*
 * Copyright 2026 CodeMatters, Lda.
 *
 * Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software distributed under
 * the License is distributed on an "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND,
 * either express or implied. See the License for the specific language governing permissions
 * and limitations under the License.
 */

package io.spine.server.storage.datastore.delivery;

import com.google.cloud.datastore.LongValue;
import com.google.cloud.datastore.Value;
import com.google.protobuf.Timestamp;
import com.google.protobuf.util.Timestamps;
import io.spine.annotation.Internal;
import io.spine.server.storage.ColumnMapping;
import io.spine.server.storage.ColumnTypeMapping;
import org.jspecify.annotations.Nullable;

import static com.google.common.base.Preconditions.checkNotNull;

/**
 * The mapping of the columns of {@link io.spine.server.delivery.InboxMessage InboxMessage}s.
 *
 * <p>Stores {@link Timestamp}s as {@code int64} values, which are the numbers of nanoseconds
 * since the Unix epoch. The native date-time type of Datastore is precise only to the microsecond.
 * This is not enough for {@link io.spine.server.delivery.InboxStorage InboxStorage}, which sorts
 * the messages by the time of receiving, and reads the next page by the time of the last message
 * in the previous one.
 *
 * <p>The columns of other types are mapped according to the rules of the original mapping.
 */
@Internal
public final class InboxColumnMapping implements ColumnMapping<Value<?>> {

    private final ColumnMapping<Value<?>> original;

    /**
     * Creates a mapping on top of the given one.
     *
     * @param original
     *         the mapping to use for all types other than {@code Timestamp}
     */
    public InboxColumnMapping(ColumnMapping<Value<?>> original) {
        this.original = checkNotNull(original);
    }

    @Override
    @SuppressWarnings("unchecked") /* The type is checked at runtime. */
    public <T> ColumnTypeMapping<T, ? extends Value<?>> of(Class<T> type) {
        checkNotNull(type);
        if (type.equals(Timestamp.class)) {
            ColumnTypeMapping<Timestamp, LongValue> rule = InboxColumnMapping::toNanos;
            return (ColumnTypeMapping<T, ? extends Value<?>>) rule;
        }
        return original.of(type);
    }

    @Override
    public ColumnTypeMapping<? extends @Nullable Object, ? extends @Nullable Value<?>> ofNull() {
        return original.ofNull();
    }

    private static LongValue toNanos(Timestamp timestamp) {
        return LongValue.of(Timestamps.toNanos(timestamp));
    }
}
