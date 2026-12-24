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
import com.google.cloud.datastore.Query;
import com.google.cloud.datastore.StructuredQuery;
import com.google.common.collect.ImmutableList;
import io.spine.query.RecordQuery;
import io.spine.query.SortBy;
import io.spine.server.storage.datastore.Kind;

import java.util.function.Function;

import static com.google.cloud.datastore.StructuredQuery.OrderBy.asc;
import static com.google.cloud.datastore.StructuredQuery.OrderBy.desc;
import static com.google.common.base.Preconditions.checkNotNull;
import static io.spine.query.Direction.ASC;

/**
 * A template of a Datastore's {@code Query} built upon some generic properties of the passed
 * {@code RecordQuery} (such as sorting and limit) and awaiting a Datastore's native {@code Filter}
 * — supplied by other routines — to produce an instance of {@code StructuredQuery} ready
 * for execution against Datastore.
 *
 * <p>The transformation of {@code RecordQuery} into one or more {@code StructuredQuery}
 * instances is a complex process. Several different parties are involved into it, including
 * {@linkplain DsFilters utility} producing the Datastore {@code Filters}.
 *
 * <p>This type serves a "staging area" by accumulating the pieces required
 * to build a proper {@code StructuredQuery}.
 */
final class QueryWithFilter implements Function<StructuredQuery.Filter, StructuredQuery<Entity>> {

    private final StructuredQuery.Builder<Entity> builder;

    QueryWithFilter(RecordQuery<?, ?> query, Kind kind) {
        checkNotNull(query);
        checkNotNull(kind);

        this.builder = Query.newEntityQueryBuilder()
                            .setKind(kind.value());
        ImmutableList<? extends SortBy<?, ?>> sorting = query.sorting();
        if (!sorting.isEmpty()) {
            for (SortBy<?, ?> sortBy : sorting) {
                var orderBy = translateSortBy(sortBy);
                builder.addOrderBy(orderBy);
            }
        }
        var limit = query.limit();
        if (limit != null && limit > 0) {
            this.builder.setLimit(limit);
        }
    }

    private static StructuredQuery.OrderBy translateSortBy(SortBy<?, ?> sortBy) {
        var column = sortBy.column();
        var columnName = column.name()
                               .value();
        return sortBy.direction() == ASC
               ? asc(columnName)
               : desc(columnName);
    }

    @Override
    public StructuredQuery<Entity> apply(StructuredQuery.Filter filter) {
        checkNotNull(filter);
        var query = builder.setFilter(filter)
                           .build();
        return query;
    }

    /**
     * Creates a new {@code StructuredQuery} without filters.
     */
    StructuredQuery<Entity> withNoFilter() {
        var result = builder.build();
        return result;
    }
}
