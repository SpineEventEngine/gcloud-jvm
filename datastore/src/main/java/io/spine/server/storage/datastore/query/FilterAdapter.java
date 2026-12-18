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

import com.google.cloud.datastore.Value;
import io.spine.query.SubjectParameter;
import io.spine.server.storage.ColumnMapping;

import static com.google.common.base.Preconditions.checkNotNull;

/**
 * A {@linkplain SubjectParameter query-parameter}-to-{@link Value} adapter
 * based on {@link ColumnMapping}.
 */
public final class FilterAdapter {

    private final ColumnMapping<Value<?>> columnMapping;

    public static FilterAdapter of(ColumnMapping<Value<?>> columnMapping) {
        checkNotNull(columnMapping);
        return new FilterAdapter(columnMapping);
    }

    private FilterAdapter(ColumnMapping<Value<?>> columnMapping) {
        this.columnMapping = columnMapping;
    }

    /**
     * Returns the column mapping used in transformation from the platform-specific values of
     * query parameters to Datastore-native {@link Value}s.
     */
    ColumnMapping<Value<?>> columnMapping() {
        return columnMapping;
    }

    /**
     * Extracts the specified parameter value from the given {@link SubjectParameter}
     * and converts it into the Datastore {@link Value}.
     *
     * @param parameter
     *         the parameter of the query
     * @return new instance of {@link Value} representing the value of the given parameter
     */
    Value<?> transformValue(SubjectParameter<?, ?, ?> parameter) {
        checkNotNull(parameter);
        var paramValue = parameter.value();
        var typeMapping = columnMapping.of(paramValue.getClass());
        var result = typeMapping.applyTo(paramValue);
        return result;
    }
}
