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

import io.spine.server.delivery.ShardSessionRecord;
import org.jspecify.annotations.Nullable;

import java.util.Optional;

/**
 * A method object telling how to modify {@link ShardSessionRecord}s — depending on its content and
 * the current state of the system — before it can be written to the storage.
 */
interface PrepareForWrite {

    /**
     * Transforms the passed instance of {@code ShardSessionRecord} depending on its content.
     *
     * @param previous
     *         the previous record currently residing in the storage, or {@code null}
     *         if there is no such record
     * @return an instance of the record ready to be written to the storage,
     *         or {@code Optional.empty()} if no storage update should be performed
     */
    Optional<ShardSessionRecord> prepare(@Nullable ShardSessionRecord previous);
}
