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

package io.spine.server.storage.datastore.record;

import com.google.cloud.datastore.Key;
import com.google.protobuf.Message;
import io.spine.server.storage.RecordSpec;
import io.spine.server.storage.datastore.DatastoreMedium;
import io.spine.server.storage.datastore.Kind;
import io.spine.server.storage.datastore.config.FlatLayout;
import io.spine.server.storage.datastore.config.RecordLayout;

import static com.google.common.base.Preconditions.checkNotNull;

/**
 * Tells how to structure Datastore Entities when persisting Protobuf messages.
 *
 * <p>Some Proto messages are more efficiently stored in an ancestor-child tree structure.
 * For others, a flat list of Entities is sufficient.
 *
 * <p>This type tells both how to structure records in terms of hierarchy, and how to transform
 * each Protobuf {@code Message} record into a Datastore Entity with its attributes.
 *
 * @param <I>
 *         the type of identifiers of the stored records
 * @param <R>
 *         the type of stored records
 */
public final class DsEntitySpec<I, R extends Message> {

    private final RecordSpec<I, R> recordSpec;
    private final RecordLayout<I, R> layout;

    /**
     * Creates a new instance of the Datastore Entity specification.
     *
     * @param recordSpec
     *         specification telling which fields of Protobuf message to store in Datastore Entity
     * @param layout
     *         ancestor-children structure to use for Datastore Entities
     */
    public DsEntitySpec(RecordSpec<I, R> recordSpec, RecordLayout<I, R> layout) {
        this.recordSpec = checkNotNull(recordSpec);
        this.layout = checkNotNull(layout);
    }

    /**
     * Creates a new instance of Datastore Entity specification with the flat Entity relations
     * (i.e. no ancestor-children hierarchy).
     *
     * @param recordSpec
     *         specification telling which fields of Protobuf message to store in Datastore Entity
     */
    public DsEntitySpec(RecordSpec<I, R> recordSpec) {
        this(recordSpec, new FlatLayout<>(recordSpec.sourceType()));
    }

    /**
     * Returns the storage specification for the persisted Protobuf message.
     */
    public RecordSpec<I, R> recordSpec() {
        return recordSpec;
    }

    /**
     * Returns the Datastore Entity layout in terms of ancestor-children hierarchy.
     */
    public RecordLayout<I, R> layout() {
        return layout;
    }

    /**
     * Creates a new Datastore Entity key for the passed record identifier.
     *
     * <p>Takes the ancestor-children layout into account.
     *
     * @param id
     *         the identifier of some stored Protobuf record to create Datastore key for
     * @param datastore
     *         Datastore facade
     * @return a new instance of Datastore Entity key
     */
    public Key keyOf(I id, DatastoreMedium datastore) {
        var key = layout.keyOf(id, datastore);
        return key;
    }

    /**
     * Returns a Datastore {@code Kind} for the stored record.
     */
    public Kind kind() {
        return layout.recordKind();
    }
}
