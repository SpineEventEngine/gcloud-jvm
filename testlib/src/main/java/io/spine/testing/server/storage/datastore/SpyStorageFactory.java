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

package io.spine.testing.server.storage.datastore;

import com.google.cloud.datastore.Datastore;
import com.google.common.annotations.VisibleForTesting;
import io.spine.server.storage.datastore.DatastoreWrapper;
import org.jspecify.annotations.Nullable;

import static com.google.common.base.Preconditions.checkNotNull;
import static java.util.Objects.requireNonNull;

/**
 * A {@link TestDatastoreStorageFactory} which allows to inject a custom {@link DatastoreWrapper}.
 */
public final class SpyStorageFactory extends TestDatastoreStorageFactory {

    private static @Nullable DatastoreWrapper injectedWrapper = null;

    /**
     * Injects a given {@code DatastoreWrapper} into the storage factory.
     *
     * <p>All storages created by this factory will operate based on the given wrapper.
     *
     * <p>Should be called before the {@code SpyStorageFactory} instance is created.
     */
    public static void injectWrapper(DatastoreWrapper wrapper) {
        checkNotNull(wrapper);
        injectedWrapper = wrapper;
    }

    public SpyStorageFactory() {
        super(requireNonNull(injectedWrapper).datastore());
    }

    @Override
    public DatastoreWrapper newDatastoreWrapper(boolean multitenant) {
        return requireNonNull(injectedWrapper);
    }

    @VisibleForTesting
    static void clearInjectedWrapper() {
        injectedWrapper = null;
    }

    @VisibleForTesting
    @Override
    protected Datastore datastore() {
        return super.datastore();
    }
}
