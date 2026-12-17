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

package io.spine.server.storage.datastore.delivery;

import io.spine.server.delivery.DeliveryTest;
import io.spine.server.storage.StorageFactory;
import io.spine.testing.SlowTest;
import io.spine.testing.logging.mute.MuteLogging;
import io.spine.testing.server.storage.datastore.EmulatorTest;
import io.spine.testing.server.storage.datastore.TestDatastoreStorageFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

/**
 * Smoke tests on {@link Delivery} functionality running on top of Datastore-backed storage.
 *
 * <p>The tests are extremely slow, so only a tiny portion of the original {@link DeliveryTest}
 * is launched.
 */
@DisplayName("Datastore-backed `Delivery` should ")
@SlowTest
@MuteLogging
@EmulatorTest
final class DsDeliverySmokeTest extends DeliveryTest {

    /**
     * The factories created by the test, the data of which is cleared after it.
     */
    private final List<TestDatastoreStorageFactory> factories = new ArrayList<>();

    @Override
    protected StorageFactory newStorageFactory() {
        var factory = TestDatastoreStorageFactory.local();
        factories.add(factory);
        return factory;
    }

    @AfterEach
    @Override
    public void tearDown() {
        super.tearDown();
        factories.forEach(TestDatastoreStorageFactory::tearDown);
        factories.clear();
    }

    @Test
    @DisplayName("deliver messages via multiple shards to multiple targets in a multi-threaded env")
    @Override
    public void manyTargets_manyShards_manyThreads() {
        super.manyTargets_manyShards_manyThreads();
    }

    @Test
    @Disabled
    @Override
    public void markDelivered() {
    }

    @Test
    @Disabled
    @Override
    public void singleTarget_singleShard_manyThreads() {
    }

    @Test
    @Disabled
    @Override
    public void manyTargets_singleShard_manyThreads() {
    }

    @Test
    @Disabled
    @Override
    public void singleTarget_manyShards_manyThreads() {
    }

    @Test
    @Disabled
    @Override
    public void singleTarget_manyShards_singleThread() {
    }

    @Test
    @Disabled
    @Override
    public void singleTarget_singleShard_singleThread() {
    }

    @Test
    @Disabled
    @Override
    public void manyTargets_singleShard_singleThread() {
    }

    @Test
    @Disabled
    @Override
    public void manyTargets_manyShards_singleThread() {
    }

    @Test
    @Disabled
    @Override
    public void withCustomStrategy() {
    }

    @Test
    @Disabled
    @Override
    public void calculateStats() {
    }

    @Test
    @Disabled
    @Override
    public void returnOptionalEmptyIfPicked() {
    }

    @Test
    @Disabled
    @Override
    public void notifyDeliveryMonitorOfDeliveryCompletion() {
    }

    @Test
    @Disabled
    @Override
    public void deliverInBatch() {
    }

    @Test
    @Disabled
    @Override
    public void deliverMessagesInOrderOfEmission() {
    }
}
