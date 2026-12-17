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
import com.google.protobuf.Message;
import io.spine.type.TypeName;

import java.util.stream.Stream;

/**
 * Converts the original {@code Entity} instances into the records of {@code <R>}.
 *
 * <p>Performs no intermediate filtering.
 *
 * @param <R>
 *         the type of the records to convert each {@code Entity} into
 */
final class ConvertAsIs<R extends Message> extends ToRecords<R> {

    /**
     * Creates a new instance of this function.
     *
     * @param type
     *         the type of converted records
     */
    ConvertAsIs(TypeName type) {
        super(type);
    }

    @Override
    protected Stream<Entity> filter(Stream<Entity> entities) {
        return entities;
    }
}
