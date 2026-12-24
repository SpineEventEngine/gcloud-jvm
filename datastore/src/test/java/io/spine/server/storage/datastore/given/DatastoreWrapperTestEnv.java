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

package io.spine.server.storage.datastore.given;

import com.google.cloud.datastore.Datastore;
import com.google.cloud.datastore.Entity;
import io.spine.server.storage.datastore.Kind;
import io.spine.testing.server.storage.datastore.TestDatastores;

/**
 * A test environment for {@link io.spine.server.storage.datastore.DatastoreWrapperTest}.
 */
public final class DatastoreWrapperTestEnv {

    public static final Kind NAMESPACE_HOLDER_KIND = Kind.of("spine.test.NAMESPACE_HOLDER_KIND");

    private static final String SERVICE_ACCOUNT_RESOURCE_PATH = "spine-dev.json";

    /**
     * Prevents instantiation of this test environment.
     */
    private DatastoreWrapperTestEnv() {
    }

    /**
     * Forces Datastore to create a namespace with the given name.
     */
    public static void ensureNamespace(String namespaceValue, Datastore datastore) {
        var keyFactory = datastore.newKeyFactory()
                                  .setNamespace(namespaceValue)
                                  .setKind(NAMESPACE_HOLDER_KIND.value());
        var entity = Entity.newBuilder(keyFactory.newKey(42L)).build();
        datastore.put(entity);
    }

    /**
     * Returns the {@code Datastore} instance connected to the Datastore emulator
     * running {@linkplain TestDatastores#local() locally}.
     */
    public static Datastore localDatastore() {
        return TestDatastores.local();
    }

    /**
     * Returns the {@code Datastore} instance connected to the Datastore instance
     * running remotely.
     *
     * <p>The connection to a remote Datastore instance is performed via the service
     * account defined by the {@code spine-dev.json} credential file.
     */
    public static Datastore remoteDatastore() {
        return TestDatastores.remote(SERVICE_ACCOUNT_RESOURCE_PATH);
    }
}
