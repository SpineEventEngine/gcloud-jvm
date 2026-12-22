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
import com.google.protobuf.Timestamp;
import com.google.protobuf.util.Timestamps;
import io.spine.annotation.Internal;
import io.spine.server.storage.ColumnTypeMapping;

/**
 * The mapping of the columns of the records that the framework stores for its own needs,
 * as told by {@link io.spine.server.storage.FrameworkRecords FrameworkRecords}.
 *
 * <p>It follows {@link DsColumnMapping}, except that it stores {@link Timestamp}s as
 * {@link LongValue}s: the numbers of nanoseconds since the Unix epoch.
 *
 * <p>Datastore date-time values keep only microseconds, rounding the nanoseconds down.
 * The framework needs the full precision of a {@code Timestamp}: it reads its records page
 * by page by time and compares the stored times exactly. A {@code LongValue} of nanoseconds
 * holds the time from 1677-09-21 to 2262-04-11, which is enough for the times of
 * the framework operations.
 *
 * <p>The framework records always use this mapping. The mapping that an application sets via
 * {@link io.spine.server.storage.datastore.DatastoreStorageFactory.Builder#setColumnMapping
 * DatastoreStorageFactory.Builder.setColumnMapping()} applies only to the records of
 * the application.
 */
@Internal
public final class FrameworkColumnMapping extends DsColumnMapping {

    @Override
    protected ImmutableMap<Class<?>, ColumnTypeMapping<?, ? extends Value<?>>> customMapping() {
        ColumnTypeMapping<Timestamp, LongValue> rule = FrameworkColumnMapping::toNanos;
        return ImmutableMap.of(Timestamp.class, rule);
    }

    private static LongValue toNanos(Timestamp timestamp) {
        return LongValue.of(Timestamps.toNanos(timestamp));
    }
}
