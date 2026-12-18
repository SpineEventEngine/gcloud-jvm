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

import com.google.protobuf.Message;
import io.spine.server.storage.RecordStorage;

/**
 * Supplies the custom implementation of the record storage.
 *
 * @param <I>
 *         the type of the identifiers of the stored records
 * @param <R>
 *         the type of the stored records
 */
@FunctionalInterface
public interface CreateStorage<I, R extends Message> {

    /**
     * Creates a record storage for the given storage configuration.
     */
    RecordStorage<I, R> apply(StorageConfiguration<I, R> configuration);
}
