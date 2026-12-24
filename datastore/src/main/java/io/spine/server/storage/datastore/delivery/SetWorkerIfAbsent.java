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

import io.spine.server.delivery.ShardIndex;
import io.spine.server.delivery.ShardSessionRecord;
import io.spine.server.delivery.WorkerId;
import org.jspecify.annotations.Nullable;

import java.util.Optional;

import static io.spine.base.Time.currentTime;
import static java.util.Objects.isNull;
import static java.util.Objects.nonNull;

/**
 * Sets the {@code worker} for the {@link ShardSessionRecord} with the specified
 * {@link ShardIndex} if the record already exists and has not been picked up.
 *
 * <p>If the record doesn't exist ({@code null} is passed), creates a new record,
 * sets the worker to it, and returns it as a result.
 */
final class SetWorkerIfAbsent implements PrepareForWrite {

    private final ShardIndex index;
    private final WorkerId worker;

    /**
     * Creates the operation for the given shard index and worker ID.
     */
    SetWorkerIfAbsent(ShardIndex index, WorkerId worker) {
        this.index = index;
        this.worker = worker;
    }

    @Override
    public Optional<ShardSessionRecord> prepare(@Nullable ShardSessionRecord previous) {
        if (nonNull(previous) && previous.hasWorker()) {
            return Optional.empty();
        }

        var builder = isNull(previous)
                      ? ShardSessionRecord.newBuilder().setIndex(index)
                      : previous.toBuilder();
        var updated = builder.setWorker(worker)
                       .setWhenLastPicked(currentTime())
                       .build();

        return Optional.of(updated);
    }
}
