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

import io.spine.annotation.Internal;
import io.spine.server.storage.datastore.DatastoreStorageFactory;

/**
 * Defines whether the storage created by the {@link DatastoreStorageFactory} uses Datastore
 * transactions for reads and writes.
 *
 * <p>This type is internal. Framework users may turn transactions on for a particular storage,
 * by calling {@link io.spine.server.storage.datastore.DatastoreStorageFactory.Builder#enableTransactions(Class)
 * DatastoreStorageFactory.newBuilder().enableTransactions(recordType)}.
 */
@Internal
public final class TxSetting {

    private final boolean txEnabled;

    /**
     * Creates a new instance of this setting, with the passed value as a feature flag for enabling
     * or disabling transactions for a particular storage.
     */
    private TxSetting(boolean txEnabled) {
        this.txEnabled = txEnabled;
    }

    /**
     * Creates a setting with disabled transactions.
     */
    public static TxSetting disabled() {
        return new TxSetting(false);
    }

    /**
     * Creates a setting with enabled transactions.
     */
    public static TxSetting enabled() {
        return new TxSetting(true);
    }

    /**
     * Tells whether the transactions should be enabled.
     */
    public boolean txEnabled() {
        return txEnabled;
    }
}
