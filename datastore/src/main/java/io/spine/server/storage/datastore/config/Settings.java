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

import com.google.common.collect.ImmutableMap;
import com.google.errorprone.annotations.CanIgnoreReturnValue;
import com.google.protobuf.Message;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import static com.google.common.base.Preconditions.checkNotNull;
import static java.util.Optional.empty;

/**
 * An abstract base for types which declare various settings for storage implementations.
 *
 * @param <S>
 *         the type of settings
 * @param <T>
 *         the type of concrete settings class
 * @param <B>
 *         the type of the builder of the {@code T}-typed settings class
 */
@SuppressWarnings("AbstractClassWithoutAbstractMethods")    /* By design. */
abstract class Settings<S, T, B> {

    /**
     * Values of settings per the type of the records served by the configured storage.
     */
    private final ImmutableMap<Class<? extends Message>, S> values;

    /**
     * Create the settings instance on top of the passed builder.
     */
    Settings(Builder<S, T, B> builder) {
        values = builder.collect();
    }

    final Optional<S> findValue(Class<? extends Message> type) {

        @Nullable S value = values.get(type);
        if (value == null) {
            return empty();
        }
        return Optional.of(value);
    }

    /**
     * The abstract base for settings builders.
     *
     * @param <S>
     *         the type of settings
     * @param <T>
     *         the type of concrete settings class
     * @param <B>
     *         the type of the concrete descendant of this {@code Builder} type
     */
    abstract static class Builder<T, S, B> {

        private final Map<Class<? extends Message>, T> values = new HashMap<>();

        /**
         * Builds a new instance of settings from the settings values configured via this builder.
         */
        public abstract S build();

        /**
         * Return the type of a particular builder implementation, for call chaining.
         */
        abstract B self();

        /**
         * Adds a setting the specific type of stored record.
         *
         * <p>Each next value added for the same stored record type overwrites
         * the previous value.
         *
         * @param recordType
         *         the type of record which storage is configured by the passed setting
         * @param value
         *         a setting value
         * @param <R>
         *         the type of the record, as a generic parameter
         * @return this instance of {@code Builder} for call chaining
         */
        @CanIgnoreReturnValue
        public <R extends Message> B add(Class<R> recordType, T value) {
            checkNotNull(recordType);
            checkNotNull(value);
            values.put(recordType, value);
            return self();
        }

        /**
         * Tells whether this builder already has a setting value for the passed record type.
         *
         * @param recordType
         *         the type of record
         * @return {@code true} if this builder already has a configured value,
         *         {@code false} otherwise
         */
        public boolean has(Class<?> recordType) {
            checkNotNull(recordType);
            return values.containsKey(recordType);
        }

        private ImmutableMap<Class<? extends Message>, T> collect() {
            ImmutableMap.Builder<Class<? extends Message>, T> builder = ImmutableMap.builder();
            for (var recordType : values.keySet()) {
                var value = values.get(recordType);
                builder.put(recordType, value);
            }
            var result = builder.build();
            return result;
        }
    }
}
