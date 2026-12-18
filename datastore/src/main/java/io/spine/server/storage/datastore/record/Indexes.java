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
import com.google.cloud.datastore.Query;
import com.google.cloud.datastore.StructuredQuery;
import io.spine.server.storage.datastore.DatastoreWrapper;
import io.spine.server.storage.datastore.Kind;
import io.spine.string.Stringifiers;
import org.jspecify.annotations.Nullable;

import java.util.Iterator;
import java.util.function.Function;

import static com.google.common.base.Preconditions.checkNotNull;
import static com.google.common.collect.Streams.stream;

/**
 * A utility for generating the
 * {@linkplain io.spine.server.storage.Storage#index() storage ID indexes}.
 *
 * @see io.spine.server.storage.Storage#index()
 */
public final class Indexes {

    /**
     * Prevents the utility class instantiation.
     */
    private Indexes() {
    }

    /**
     * Retrieves the ID index for the given {@code kind} or the storage records.
     *
     * @param datastore
     *         datastore to get the indexes for
     * @param kind
     *         the kind if the records in the datastore
     * @param <I>
     *         type of the IDs to retrieve
     * @return an {@link Iterator} of the IDs matching given record kind
     */
    public static <I>
    Iterator<I> indexIterator(DatastoreWrapper datastore, Kind kind, Class<I> idType) {
        checkNotNull(datastore);
        checkNotNull(kind);
        checkNotNull(idType);

        StructuredQuery<Key> query = Query.newKeyQueryBuilder()
                                          .setKind(kind.value())
                                          .build();
        Iterator<Key> allEntities = datastore.read(query);
        @SuppressWarnings("UnstableApiUsage")   /* Guava's `Streams.stream` is OK in this case. */
        var idIterator = stream(allEntities)
                .map(idExtractor(idType))
                .iterator();
        return idIterator;
    }

    private static <I> Function<Key, @Nullable I> idExtractor(Class<I> idType) {
        return key -> {
            checkNotNull(key);
            var stringId = key.getName();
            var id = Stringifiers.fromString(stringId, idType);
            return id;
        };
    }
}
