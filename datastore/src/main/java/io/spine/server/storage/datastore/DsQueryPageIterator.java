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

package io.spine.server.storage.datastore;

import com.google.cloud.datastore.StructuredQuery;
import org.jspecify.annotations.Nullable;

import java.util.Iterator;
import java.util.NoSuchElementException;

/**
 * A lazy iterator over pages retrieved by reading from Datastore using queries.
 *
 * <p>Each page is represented by a {@link DsQueryIterator}. The pages are formed by performing
 * batch reads restricted to the {@linkplain StructuredQuery#getLimit() query limit}, and reusing
 * the cursor for consequent operations.
 *
 * <p>This iterators contents can be used in paginated manner or combined to a single iterator
 * using the {@code flatMap}.
 *
 * <p>If the limit is not specified, then the page size is determined by the Datastore
 * query restrictions.
 *
 * @param <R>
 *         the type of queried objects
 */
final class DsQueryPageIterator<R> implements Iterator<DsQueryIterator<R>> {

    private final DatastoreWrapper datastore;

    private DsQueryIterator<R> currentPage;
    private @Nullable DsQueryIterator<R> nextPage;

    DsQueryPageIterator(StructuredQuery<R> query, DatastoreWrapper datastore) {
        this.datastore = datastore;
        this.currentPage = datastore.read(query);
    }

    @Override
    public boolean hasNext() {
        if (nextPage == null) {
            nextPage = loadNextPage();
        }
        return nextPage.hasNext();
    }

    @Override
    public DsQueryIterator<R> next() {
        if (nextPage == null) {
            currentPage = loadNextPage();
        } else {
            currentPage = nextPage;
            nextPage = null;
        }
        if (!currentPage.hasNext()) {
            throw new NoSuchElementException("The paginated query results Iterator is empty.");
        }
        return currentPage;
    }

    private DsQueryIterator<R> loadNextPage() {
        var nextPageQuery = currentPage.nextPageQuery();
        return datastore.read(nextPageQuery);
    }
}
