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

package io.spine.server.storage.datastore.tenant;

import io.spine.annotation.SPI;

/**
 * A factory of {@link NamespaceConverter}s.
 *
 * <p>Unlike a standalone {@link NamespaceConverter}, a factory is given the multi-tenancy
 * setting of the storage and may produce a different converter for single-tenant and
 * multi-tenant environments.
 *
 * <p>Supply a custom implementation to
 * {@link io.spine.server.storage.datastore.DatastoreStorageFactory.Builder#setConverterFactory(NamespaceConverterFactory)
 * DatastoreStorageFactory.newBuilder().setConverterFactory(...)} to override the
 * {@linkplain #defaults() default} namespace conversion. If the same converter suffices
 * regardless of multi-tenancy, prefer the simpler
 * {@link io.spine.server.storage.datastore.DatastoreStorageFactory.Builder#setNamespaceConverter(NamespaceConverter)
 * setNamespaceConverter(NamespaceConverter)} instead.
 */
@FunctionalInterface
@SPI
public interface NamespaceConverterFactory {

    /**
     * Creates a new instance of {@code NamespaceConverter} taking the passed multi-tenancy setting
     * into account.
     *
     * @param multitenant
     *         {@code true} if the created converter should support multi-tenant environment,
     *         {@code false} otherwise
     * @return new converter instance
     */
    NamespaceConverter get(boolean multitenant);

    /**
     * Creates an instance of the {@code NamespaceConverterFactory} with the framework default
     * conversion implementation.
     *
     * @return a new instance of {@code NamespaceConverterFactory} with the default converter
     *         implementations used
     */
    static NamespaceConverterFactory defaults() {
        return DefaultNamespaceConverter::new;
    }
}
