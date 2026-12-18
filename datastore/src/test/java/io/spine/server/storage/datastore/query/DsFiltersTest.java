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

import com.google.cloud.datastore.TimestampValue;
import com.google.protobuf.Timestamp;
import io.spine.base.Time;
import io.spine.client.ArchivedColumn;
import io.spine.client.DeletedColumn;
import io.spine.server.storage.datastore.config.DsColumnMapping;
import io.spine.test.storage.StgProject;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static com.google.cloud.Timestamp.ofTimeSecondsAndNanos;
import static com.google.cloud.datastore.StructuredQuery.CompositeFilter.and;
import static com.google.cloud.datastore.StructuredQuery.PropertyFilter.eq;
import static com.google.cloud.datastore.StructuredQuery.PropertyFilter.gt;
import static com.google.cloud.datastore.StructuredQuery.PropertyFilter.le;
import static com.google.cloud.datastore.StructuredQuery.PropertyFilter.lt;
import static com.google.common.truth.Truth.assertThat;
import static io.spine.server.storage.datastore.query.DsFilters.fromPredicate;
import static io.spine.test.storage.StgProject.Column.dueDate;
import static io.spine.test.storage.StgProject.Column.idString;
import static io.spine.testing.Assertions.assertHasPrivateParameterlessCtor;
import static io.spine.testing.DisplayNames.HAVE_PARAMETERLESS_CTOR;

@DisplayName("`DsFilters` should")
final class DsFiltersTest {

    @Test
    @DisplayName(HAVE_PARAMETERLESS_CTOR)
    void testPrivateCtor() {
        assertHasPrivateParameterlessCtor(DsFilters.class);
    }

    @Test
    @DisplayName("generate filters from query predicates with multiple complex `either()` groups")
    void testCompositeEither() {
        var idStringValue = "42";
        var archivedValue = true;
        var deletedValue = true;

        var query =
                StgProject.query()
                          .either(project -> project.idString().isGreaterThan(idStringValue)
                                                    .where(ArchivedColumn.is(), archivedValue),
                                  project -> project.idString().isLessThan(idStringValue)
                                                    .where(DeletedColumn.is(), deletedValue))
                          .build();

        var adapter = FilterAdapter.of(new DsColumnMapping());
        var subject = query.subject();
        var filters =
                fromPredicate(subject.predicate(), adapter);

        var assertFilters = assertThat(filters);
        var idStringColumnName = idString().name()
                                           .value();
        assertFilters.contains(and(gt(idStringColumnName, idStringValue),
                                   eq(ArchivedColumn.instance()
                                                    .toString(), archivedValue)));
        assertFilters.contains(and(lt(idStringColumnName, idStringValue),
                                   eq(DeletedColumn.instance()
                                                   .toString(), deletedValue)));
    }

    @Test
    @DisplayName("generate filters from query predicates with multiple simple `either()` groups")
    void testFlatEither() {
        var idStringValue = "42";
        var dueDateValue = Time.currentTime();

        var query =
                StgProject.query()
                          .either(project -> project.idString().isGreaterThan(idStringValue),
                                  project -> project.dueDate().isLessThan(dueDateValue))
                          .build();

        var adapter = FilterAdapter.of(new DsColumnMapping());
        var subject = query.subject();
        var filters = fromPredicate(subject.predicate(), adapter);

        var assertFilters = assertThat(filters);
        var idStringColumnName = idString().name()
                                           .value();
        var expectedDueDate = toTimestampValue(dueDateValue);
        var dueDateColumnName = dueDate().name()
                                         .value();
        assertFilters.contains(gt(idStringColumnName, idStringValue));
        assertFilters.contains(lt(dueDateColumnName, expectedDueDate));
    }

    private static TimestampValue toTimestampValue(Timestamp dueDateValue) {
        return TimestampValue.of(
                ofTimeSecondsAndNanos(dueDateValue.getSeconds(), dueDateValue.getNanos())
        );
    }

    @Test
    @DisplayName("generate filters from a single `Query` predicate")
    void testSingleParameter() {
        var idStringValue = "314";

        var query =
                StgProject.query()
                          .idString()
                          .isLessOrEqualTo(idStringValue)
                          .build();

        var columnFilterAdapter = FilterAdapter.of(new DsColumnMapping());
        var filters =
                fromPredicate(query.subject()
                                   .predicate(), columnFilterAdapter);
        var assertFilters = assertThat(filters);
        assertFilters.contains(and(le(idString().name()
                                                .value(), idStringValue)));
    }

    @Test
    @DisplayName("generate filters for a `Query` with a empty predicate")
    void testEmptyParameters() {
        var emptyPredicate =
                StgProject.query()
                          .build()
                          .subject()
                          .predicate();
        var filters =
                fromPredicate(emptyPredicate, FilterAdapter.of(new DsColumnMapping()));
        var assertFilters = assertThat(filters);
        assertFilters.isNotNull();
        assertFilters.isEmpty();
    }
}
