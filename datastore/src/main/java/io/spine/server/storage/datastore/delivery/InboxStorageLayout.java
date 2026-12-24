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

import io.spine.query.QueryPredicate;
import io.spine.query.RecordQuery;
import io.spine.server.delivery.InboxMessage;
import io.spine.server.delivery.InboxMessageId;
import io.spine.server.delivery.ShardIndex;
import io.spine.server.storage.datastore.config.EntityGroupLayout;
import io.spine.server.storage.datastore.record.RecordId;

import java.util.Optional;

import static io.spine.server.delivery.InboxColumn.inbox_shard;
import static io.spine.util.Exceptions.newIllegalArgumentException;

/**
 * Describes the ancestor-child structure of {@link InboxMessage}s stored as Datastore entities.
 *
 * <p>{@code InboxMessage} are grouped by the indexes of shards to which they belong.
 */
public final class InboxStorageLayout
        extends EntityGroupLayout<InboxMessageId, InboxMessage, ShardIndex> {

    /**
     * Creates a new instance of the layout.
     */
    public InboxStorageLayout() {
        super(InboxMessage.class, ShardIndex.class);
    }

    @Override
    protected RecordId toAncestorRecordId(InboxMessageId id) {
        var index = id.getIndex();
        var result = RecordId.ofEntityId(index);
        return result;
    }

    @Override
    protected RecordId extractAncestorId(RecordQuery<InboxMessageId, InboxMessage> query) {
        var subject = query.subject();
        var idValues = subject.id()
                              .values();
        var sizeOfIds = idValues.size();
        if (sizeOfIds > 1) {
            throw newIllegalArgumentException(
                    "Expected a single parent IDs for an `InboxMessage` query, but got %s.",
                    sizeOfIds);
        }
        if (sizeOfIds == 1) {
            var queriedId = idValues.iterator()
                                    .next();
            return toAncestorRecordId(queriedId);
        }
        var predicate = subject.predicate();
        var referencedShard = findShardIn(predicate);
        if (referencedShard.isPresent()) {
            var value = referencedShard.get();
            var result = RecordId.ofEntityId(value);
            return result;
        }
        throw newIllegalArgumentException(
                "Cannot detect the parent ID for the query fetching `InboxMessage`s. " +
                        "Query = `%s`.", query);
    }

    @SuppressWarnings("MethodWithMultipleLoops")    /* For brevity. */
    private static Optional<ShardIndex> findShardIn(QueryPredicate<InboxMessage> predicate) {
        var parameters = predicate.allParams();
        for (var parameter : parameters) {
            var columnName = parameter.column()
                                      .name();
            if (columnName.equals(inbox_shard.name())) {
                var shard = (ShardIndex) parameter.value();
                return Optional.of(shard);
            }
        }
        for (var child : predicate.children()) {
            var maybeResult = findShardIn(child);
            if (maybeResult.isPresent()) {
                return maybeResult;
            }
        }
        return Optional.empty();
    }

    @Override
    protected RecordId asRecordId(InboxMessageId id) {
        var result = RecordId.of(id.getUuid());
        return result;
    }
}
