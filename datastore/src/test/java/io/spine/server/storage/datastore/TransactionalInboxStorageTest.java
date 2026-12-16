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

package io.spine.server.storage.datastore;

import io.spine.server.delivery.InboxMessage;
import io.spine.server.delivery.InboxStorageTest;
import io.spine.server.storage.StorageFactory;
import io.spine.server.storage.datastore.delivery.InboxStorageLayout;
import io.spine.testing.server.storage.datastore.EmulatorTest;
import io.spine.testing.server.storage.datastore.TestDatastoreStorageFactory;
import io.spine.testing.server.storage.datastore.TestDatastores;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;

/**
 * Tests the {@code InboxStorage} with the transactions/tree-layout enabled.
 *
 * @see InboxStorageLayout for more details on ancestor-child relations used for this test suite
 */
@EmulatorTest
final class TransactionalInboxStorageTest extends InboxStorageTest {

    private static final TestDatastoreStorageFactory datastoreFactory = withTransactionalInbox();

    @BeforeAll
    static void setUpClass() {
        datastoreFactory.setUp();
    }

    private static TestDatastoreStorageFactory withTransactionalInbox() {
        var builder =
                DatastoreStorageFactory.newBuilderWithDefaults(TestDatastores.local())
                                       .enableTransactions(InboxMessage.class)
                                       .organizeRecords(InboxMessage.class,
                                                        new InboxStorageLayout());
        var factory = TestDatastoreStorageFactory.basedOn(builder);
        return factory;
    }

    @Override
    protected StorageFactory storageFactory() {
        return datastoreFactory;
    }

    @AfterEach
    void tearDownTest() {
        datastoreFactory.clear();
    }

    @AfterAll
    static void tearDownClass() {
        datastoreFactory.tearDown();
    }
}
