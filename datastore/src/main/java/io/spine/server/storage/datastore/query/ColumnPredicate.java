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

import com.google.cloud.Timestamp;
import com.google.cloud.datastore.Entity;
import com.google.common.collect.ImmutableList;
import com.google.protobuf.Message;
import io.spine.query.QueryPredicate;
import io.spine.query.Subject;
import io.spine.query.SubjectParameter;
import org.jspecify.annotations.Nullable;

import java.util.function.Predicate;

import static io.spine.util.Exceptions.newIllegalArgumentException;

/**
 * Tests if a Datastore Entity matches the parameters defined
 * by the {@linkplain Subject query subject}.
 *
 * <p>Timestamps are compared to the microsecond, as a Datastore query compares them.
 *
 * @param <I>
 *         the type of the identifiers of the queried records
 * @param <R>
 *         the type of the queried records
 * @implNote The methods of this type rely upon the provided instance of {@link
 *         FilterAdapter}, therefore cannot be made {@code static}.
 */
final class ColumnPredicate<I, R extends Message> implements Predicate<Entity> {

    private static final int NANOS_PER_MICROSECOND = 1_000;

    private final Subject<I, R> querySubject;
    private final FilterAdapter adapter;

    /**
     * Creates a new predicate instance.
     *
     * @param querySubject
     *         a subject of the {@code RecordQuery} to test against
     * @param adapter
     *         an adapter of values of the query parameters to Datastore-native types
     */
    ColumnPredicate(Subject<I, R> querySubject, FilterAdapter adapter) {
        this.querySubject = querySubject;
        this.adapter = adapter;
    }

    @Override
    public boolean test(@Nullable Entity entity) {
        if (entity == null) {
            return false;
        }

        var root = querySubject.predicate();
        var result = testPredicate(root, entity);
        return result;
    }

    @SuppressWarnings("UnnecessaryDefault") // We want safety net here.
    private boolean testPredicate(QueryPredicate<R> predicate, Entity entity) {
        var operator = predicate.operator();
        var parameters = predicate.allParams();
        var children = predicate.children();

        var match = switch (operator) {
            case AND -> checkAnd(entity, parameters, children);
            case OR -> checkOr(entity, parameters, children);
            default -> throw newIllegalArgumentException(
                    "Unknown logical operator `%s`.", operator
            );
        };
        return match;
    }

    private boolean checkAnd(Entity entity,
                             ImmutableList<SubjectParameter<?, ?, ?>> params,
                             ImmutableList<QueryPredicate<R>> children) {
        return !checkAndParams(entity, params) && !checkAndChildren(entity, children);
    }

    private boolean checkAndChildren(Entity entity, ImmutableList<QueryPredicate<R>> children) {
        for (var child : children) {
            var matches = testPredicate(child, entity);
            if (!matches) {
                return true;
            }
        }
        return false;
    }

    private boolean checkAndParams(Entity entity, ImmutableList<SubjectParameter<?, ?, ?>> params) {
        for (var param : params) {
            var matches = checkParamValue(param, entity);
            if (!matches) {
                return true;
            }
        }
        return false;
    }

    private boolean checkOr(Entity entity,
                            ImmutableList<SubjectParameter<?, ?, ?>> params,
                            ImmutableList<QueryPredicate<R>> children) {
        // A disjunction matches if any of its parameters or child predicates matches.
        // An empty disjunction (no parameters and no children) imposes no constraint and
        // therefore matches. The `children` must be taken into account here: an `OR` node
        // with no own parameters but with child predicates (e.g. a composite `either(...)`)
        // is still driven by those children. By design, this is intended to behave like the
        // in-memory `RecordQueryMatcher` so that a query selects the same records either way.
        return (params.isEmpty() && children.isEmpty())
                || checkOrParams(entity, params)
                || checkOrChildren(entity, children);
    }

    private boolean checkOrChildren(Entity entity, ImmutableList<QueryPredicate<R>> children) {
        for (var child : children) {
            var matches = testPredicate(child, entity);
            if (matches) {
                return true;
            }
        }
        return false;
    }

    private boolean checkOrParams(Entity entity, ImmutableList<SubjectParameter<?, ?, ?>> params) {
        for (var param : params) {
            var matches = checkParamValue(param, entity);
            if (matches) {
                return true;
            }
        }
        return false;
    }

    private boolean checkParamValue(SubjectParameter<?, ?, ?> parameter, Entity entity) {
        var columnName = parameter.column()
                                  .name()
                                  .value();
        if (!entity.contains(columnName)) {
            return false;
        }
        var typedActual = entity.getValue(columnName);
        var actual = asStored(typedActual.get());
        var typedExpected = adapter.transformValue(parameter);
        var expected = asStored(typedExpected.get());
        var operator = parameter.operator();
        var result = operator.eval(actual, expected);
        return result;
    }

    /**
     * Returns the given value as Datastore stores it.
     *
     * <p>Datastore stores date-time values precise only to the microsecond, rounding
     * the rest down. A Datastore query compares them to the microsecond too. This method
     * rounds a {@code Timestamp} down to the microsecond, so that the entities read by
     * their IDs are matched the same way as the entities found by a Datastore query.
     *
     * <p>A {@code Timestamp} that has no digits below the microsecond, such as one read
     * from Datastore, is returned as is. So are the values of other types.
     */
    private static @Nullable Object asStored(@Nullable Object value) {
        if (!(value instanceof Timestamp timestamp)) {
            return value;
        }
        var nanos = timestamp.getNanos();
        var belowMicros = nanos % NANOS_PER_MICROSECOND;
        if (belowMicros == 0) {
            return timestamp;
        }
        return Timestamp.ofTimeSecondsAndNanos(timestamp.getSeconds(), nanos - belowMicros);
    }
}
