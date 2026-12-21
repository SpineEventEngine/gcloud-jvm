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

package io.spine.server.storage.datastore.config;

import com.google.cloud.datastore.LongValue;
import com.google.cloud.datastore.Value;
import com.google.common.collect.ImmutableMap;
import com.google.common.collect.ImmutableSet;
import com.google.protobuf.Message;
import com.google.protobuf.Timestamp;
import com.google.protobuf.util.Timestamps;
import io.spine.annotation.Internal;
import io.spine.core.Event;
import io.spine.server.delivery.CatchUp;
import io.spine.server.delivery.InboxMessage;
import io.spine.server.delivery.ShardSessionRecord;
import io.spine.server.entity.EntityStateKey;
import io.spine.server.storage.ColumnMapping;
import io.spine.server.storage.ColumnTypeMapping;
import io.spine.server.storage.RecordSpec;

import static com.google.common.base.Preconditions.checkNotNull;

/**
 * The records that the framework stores for its own needs.
 *
 * <p>The columns of these records always use {@linkplain #columnMapping() the mapping of
 * the framework}, which stores {@code Timestamp}s as nanoseconds in {@link LongValue}s.
 * The mapping that an application sets via
 * {@link io.spine.server.storage.datastore.DatastoreStorageFactory.Builder#setColumnMapping
 * DatastoreStorageFactory.Builder.setColumnMapping()} applies only to the records of
 * the application. The framework relies on the format of these columns. For example, it reads
 * the events page by page by the time of their creation, so the stored time must keep
 * the nanoseconds.
 *
 * <p>The framework records are:
 * <ul>
 *     <li>the {@link Event}s of the event store and of the event history of entities;
 *     <li>the {@link InboxMessage}s;
 *     <li>the states of the {@link CatchUp} processes;
 *     <li>the state history of entities, which has {@link EntityStateKey}s as identifiers;
 *     <li>the sessions of the delivery shards, which
 *         {@link io.spine.server.storage.datastore.delivery.DsSessionStorage DsSessionStorage}
 *         stores.
 * </ul>
 *
 * <p>The state history is told apart by the type of its identifiers, because the source type
 * of its records is the class of the entity state, as it is for the entity storage.
 */
@Internal
public final class FrameworkRecords {

    private static final ImmutableSet<Class<? extends Message>> sourceTypes =
            ImmutableSet.of(Event.class, InboxMessage.class, CatchUp.class,
                            ShardSessionRecord.class);

    /** Prevents instantiation of this utility class. */
    private FrameworkRecords() {
    }

    /**
     * Tells whether the records of the given specification are stored by the framework
     * for its own needs.
     */
    public static boolean includes(RecordSpec<?, ?> spec) {
        checkNotNull(spec);
        return sourceTypes.contains(spec.sourceType())
                || spec.idType().equals(EntityStateKey.class);
    }

    /**
     * Returns the column mapping for the framework records.
     *
     * <p>It follows {@link DsColumnMapping}, except that it stores {@link Timestamp}s as
     * {@link LongValue}s: the numbers of nanoseconds since the Unix epoch.
     */
    public static ColumnMapping<Value<?>> columnMapping() {
        return new FrameworkColumnMapping();
    }

    /**
     * The mapping of the columns of the framework records.
     *
     * <p>Datastore date-time values keep only microseconds, rounding the nanoseconds down.
     * The framework needs the full precision of a {@code Timestamp}: it reads its records
     * page by page by time and compares the stored times exactly. A {@code LongValue} of
     * nanoseconds holds the time from 1677-09-21 to 2262-04-11, which is enough for the times
     * of the framework operations.
     */
    private static final class FrameworkColumnMapping extends DsColumnMapping {

        @Override
        protected ImmutableMap<Class<?>, ColumnTypeMapping<?, ? extends Value<?>>>
        customMapping() {
            ColumnTypeMapping<Timestamp, LongValue> rule = FrameworkColumnMapping::toNanos;
            return ImmutableMap.of(Timestamp.class, rule);
        }

        private static LongValue toNanos(Timestamp timestamp) {
            return LongValue.of(Timestamps.toNanos(timestamp));
        }
    }
}
