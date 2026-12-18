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

import com.google.cloud.datastore.Key;
import com.google.cloud.datastore.StructuredQuery;
import com.google.protobuf.Message;
import io.spine.query.RecordQuery;
import io.spine.server.storage.datastore.DatastoreMedium;
import io.spine.server.storage.datastore.Kind;
import io.spine.server.storage.datastore.record.RecordId;

import java.util.Optional;

/**
 * Describes the type of storage layout, in which the records are stored in a flat structure.
 *
 * @param <I>
 *         the type of the identifiers of the stored records
 * @param <R>
 *         the type of the stored records
 */
public final class FlatLayout<I, R extends Message> extends RecordLayout<I, R> {

    /**
     * Creates a new flat layout for the stored records of passed type.
     */
    public FlatLayout(Class<? extends Message> domainType) {
        super(domainType);
    }

    /**
     * Creates a new flat layout storing the records under the given
     * Datastore Entity {@code Kind}.
     */
    public FlatLayout(Kind kind) {
        super(kind);
    }

    @Override
    protected RecordId asRecordId(I id) {
        return RecordId.ofEntityId(id);
    }

    @Override
    public Key keyOf(I id, DatastoreMedium datastore) {
        var recordId = asRecordId(id);
        return newKey(recordId, datastore);
    }

    /**
     * Always returns {@code Optional.empty()}, since the layout of records
     * has no ancestor-child hierarchy.
     */
    @Override
    public Optional<StructuredQuery.Filter> ancestorFilter(RecordQuery<I, R> query,
                                                           DatastoreMedium datastore) {
        return Optional.empty();
    }
}
