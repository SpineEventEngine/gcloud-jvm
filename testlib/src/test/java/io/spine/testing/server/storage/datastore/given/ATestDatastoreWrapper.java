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

package io.spine.testing.server.storage.datastore.given;

import com.google.cloud.datastore.Datastore;
import io.spine.testing.server.storage.datastore.TestDatastoreWrapper;

public final class ATestDatastoreWrapper extends TestDatastoreWrapper {

    private boolean waitedForConsistency;

    private ATestDatastoreWrapper(Datastore datastore, boolean waitForConsistency) {
        super(datastore, waitForConsistency);
    }

    public static ATestDatastoreWrapper wrap(Datastore datastore, boolean waitForConsistency) {
        return new ATestDatastoreWrapper(datastore, waitForConsistency);
    }

    @Override
    protected void doWaitForConsistency() {
        super.doWaitForConsistency();
        waitedForConsistency = true;
    }

    public boolean waitedForConsistency() {
        return waitedForConsistency;
    }
}
