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
import io.spine.server.storage.RecordSpec;

import java.util.Optional;

import static io.spine.util.Exceptions.newIllegalStateException;

/**
 * A set of functions supplying the custom storage implementations, as specified
 * by library end-users.
 *
 * <p>This type is internal. The library users are able to supply the custom storage implementation
 * per stored record type via
 * {@link io.spine.server.storage.datastore.DatastoreStorageFactory.Builder#useRecordStorage(Class,
 * Class, CreateRecordStorage) DatastoreStorageFactory.newBuilder().useRecordStorage(IdClass,
 * RecordClass, CreateRecordStorage)} for plain records
 * and {@link io.spine.server.storage.datastore.DatastoreStorageFactory.Builder#useEntityStorage(Class,
 * CreateEntityStorage) DatastoreStorageFactory.newBuilder().useEntityStorage(EntityStateClass,
 * CreateEntityStorage)} for Entities.
 */
@Internal
public final class CustomStorages
        extends Settings<CreateStorage<?, ?>, CustomStorages, CustomStorages.Builder> {

    private CustomStorages(Builder builder) {
        super(builder);
    }

    /**
     * Finds a callback to create a custom storage basing on the specification of the record
     * for which a custom storage is to be created.
     *
     * @param spec
     *         the specification of the record
     * @param <I>
     *         the type of identifiers of the stored record
     * @param <R>
     *         the type of stored records
     * @return a callback to create a custom storage wrapped into {@code Optional},
     *         or {@code Optional.empty()} in case none was found
     */
    public <I, R extends Message> Optional<CreateStorage<I, R>> find(RecordSpec<I, R> spec) {
        var domainType = spec.sourceType();
        var optional = findValue(domainType);
        Optional<CreateStorage<I, R>> result =
                optional.map(callback -> cast(callback, spec.idType(), domainType));
        return result;
    }

    @SuppressWarnings("unchecked")      /* Handling the exception just below. */
    private static <I, R extends Message>
    CreateStorage<I, R> cast(CreateStorage<?, ?> fn,
                             Class<I> idType, Class<? extends Message> domainType) {
        CreateStorage<I, R> result;
        try {
            result = (CreateStorage<I, R>) fn;
        } catch (ClassCastException e) {
            throw newIllegalStateException(
                    e, "Cannot cast the custom storage function" +
                            " to the expected type `CreateStorage<%s, %s>`",
                    idType.getName(), domainType.getName()
            );
        }
        return result;
    }

    /**
     * Creates a new {@code Builder} instance for this type.
     */
    public static Builder newBuilder() {
        return new Builder();
    }

    public static final class Builder
            extends Settings.Builder<CreateStorage<?, ?>, CustomStorages, CustomStorages.Builder> {

        private Builder() {
            super();
        }

        @Override
        Builder self() {
            return this;
        }

        /**
         * Builds a new instance of {@link CustomStorages} from the callbacks configured via
         * this builder.
         */
        @Override
        public CustomStorages build() {
            return new CustomStorages(this);
        }
    }
}
