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
import io.spine.annotation.Internal;

/**
 * The settings of transactional behavior for storage implementations available
 * through the {@linkplain io.spine.server.storage.datastore.DatastoreStorageFactory Datastore
 * storage factory}.
 *
 * <p>This type is internal. The library users may enable the transactional behavior for the stored
 * records via
 * {@link io.spine.server.storage.datastore.DatastoreStorageFactory.Builder#enableTransactions(Class)
 * DatastoreStorageFactory.newBuilder().enableTransactions(...)}.
 */
@Internal
public final class TxSettings
        extends Settings<TxSetting, TxSettings, TxSettings.Builder> {

    private TxSettings(Builder builder) {
        super(builder);
    }

    /**
     * Creates a new builder for this container.
     */
    public static Builder newBuilder() {
        return new Builder();
    }

    /**
     * Obtains the transactional setting for the storage of the records of the specified type.
     *
     * <p>If no transactional setting was not customized by the library user,
     * transactions are {@linkplain TxSetting#disabled() disabled}.
     *
     * @param recordType
     *         the type of records
     * @param <R>
     *         the type of records, as a bounding generic parameter
     * @return the transactional setting for the storage
     */
    public <R extends Message> TxSetting find(Class<R> recordType) {
        var optional = findValue(recordType);
        var result = optional.orElseGet(TxSetting::disabled);
        return result;
    }

    /**
     * A builder of {@code TxSettings}.
     */
    public static final class Builder
            extends Settings.Builder<TxSetting, TxSettings, TxSettings.Builder> {

        /**
         * Prevents this builder from direct instantiation.
         */
        private Builder() {
            super();
        }

        @Override
        public final TxSettings build() {
            return new TxSettings(this);
        }

        @Override
        Builder self() {
            return this;
        }
    }
}
