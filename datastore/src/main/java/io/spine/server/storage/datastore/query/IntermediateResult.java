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

package io.spine.server.storage.datastore.query;

import com.google.cloud.datastore.Entity;
import org.jspecify.annotations.Nullable;

import java.util.List;

import static java.util.Collections.unmodifiableList;

/**
 * The result obtained from Datastore directly by sending one or more queries to it.
 *
 * <p>In order to be returned as a lookup result, needs to be post-processed in memory.
 */
final class IntermediateResult {

    private final List<@Nullable Entity> entities;

    /**
     * Creates a new instance by referencing (not copying) the given list of Entities.
     *
     * @param entities
     *         list of Datastore entities, some of which may be {@code null} in case
     *         they were queried by identifiers, and the requested records
     *         were missing from the underlying storage
     * @apiNote This ctor does not utilize an {@code ImmutableList},
     *         as it cannot contain {@code null}s.
     */
    @SuppressWarnings("AssignmentOrReturnOfFieldWithMutableType")  /* To improve performance. */
    IntermediateResult(List<@Nullable Entity> entities) {
        this.entities = entities;
    }

    /**
     * Returns the list of entities being an intermediate result of querying.
     *
     * <p>The obtained list may contain {@code null}s if the records requested by IDs were
     * missing in the storage.
     *
     * <p>The returned list is unmodifiable.
     *
     * @apiNote Guava's {@code ImmutableList} is not applicable here, as it isn't capable of
     *         holding {@code null} values
     */
    List<@Nullable Entity> entities() {
        return unmodifiableList(entities);
    }
}
