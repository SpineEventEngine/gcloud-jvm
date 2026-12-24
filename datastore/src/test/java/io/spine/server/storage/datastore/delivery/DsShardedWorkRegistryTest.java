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

import com.google.common.testing.NullPointerTester;
import com.google.errorprone.annotations.CanIgnoreReturnValue;
import com.google.protobuf.util.Timestamps;
import io.spine.server.NodeId;
import io.spine.server.delivery.ShardIndex;
import io.spine.server.delivery.ShardSessionRecord;
import io.spine.server.delivery.ShardedWorkRegistry;
import io.spine.server.delivery.ShardedWorkRegistryTest;
import io.spine.server.delivery.WorkerId;
import io.spine.testing.server.storage.datastore.EmulatorTest;
import io.spine.testing.server.storage.datastore.TestDatastoreStorageFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicReference;

import static com.google.common.truth.Truth.assertThat;
import static io.spine.base.Identifier.newUuid;
import static io.spine.server.ContextSpec.singleTenant;
import static io.spine.server.storage.datastore.given.TestShardIndex.newIndex;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

@DisplayName("`DsShardedWorkRegistry` should")
@EmulatorTest
final class DsShardedWorkRegistryTest extends ShardedWorkRegistryTest {

    private static final ShardIndex index = newIndex(1, 15);
    private static final NodeId node = newNode();

    private final TestDatastoreStorageFactory factory = TestDatastoreStorageFactory.local();
    private DsShardedWorkRegistry registry;

    @BeforeEach
    void setUp() {
        factory.setUp();
        var context = singleTenant(DsShardedWorkRegistryTest.class.getName());
        registry = new DsShardedWorkRegistry(factory, context);
    }

    @AfterEach
    void tearDown() {
        factory.tearDown();
    }

    @Override
    protected ShardedWorkRegistry registry() {
        return registry;
    }

    @Nested
    @DisplayName("pick up")
    class PickUp {

        @Test
        @DisplayName("a shard and write the corresponding record to the storage")
        void pickUp() {
            assertPickUp(index);
        }

        @Test
        @DisplayName("shards from different threads within the same node using different worker IDs")
        void pickUpFromDifferentThreads() throws InterruptedException {
            var firstWorker = new AtomicReference<WorkerId>();
            var firstPickUp = new Thread(() -> {
                var index = newIndex(1, 15);
                var record = assertPickUp(index);
                firstWorker.set(record.getWorker());
            });
            firstPickUp.start();

            var secondWorker = new AtomicReference<WorkerId>();
            var secondPickUp = new Thread(() -> {
                var index = newIndex(2, 15);
                var record = assertPickUp(index);
                secondWorker.set(record.getWorker());
            });
            secondPickUp.start();

            firstPickUp.join();
            secondPickUp.join();

            assertNotEquals(
                    firstWorker.get(),
                    secondWorker.get()
            );
        }

        @CanIgnoreReturnValue
        private ShardSessionRecord assertPickUp(ShardIndex index) {
            var outcome = registry.pickUp(index, node);
            assertThat(outcome.hasSession()).isTrue();
            assertThat(outcome.getSession()
                              .getIndex()).isEqualTo(index);

            var record = readSingleRecord(index);
            assertThat(record.getIndex()).isEqualTo(index);
            assertThat(record.getWorker()
                             .getNodeId()).isEqualTo(node);

            return record;
        }
    }

    @Test
    @DisplayName("not be able to pick up the shard if it's already picked up")
    void cannotPickUpIfTaken() {
        var outcome = registry.pickUp(index, node);
        assertThat(outcome.hasSession())
                .isTrue();

        var capturingWorker = outcome.getSession()
                                     .getWorker();

        var sameIdxSameNode = registry.pickUp(index, node);
        assertThat(sameIdxSameNode.hasSession()).isFalse();
        assertThat(sameIdxSameNode.getAlreadyPicked()
                                  .getWorker()).isEqualTo(capturingWorker);

        var sameIdxAnotherNode = registry.pickUp(index, newNode());
        assertThat(sameIdxAnotherNode.hasSession()).isFalse();
        assertThat(sameIdxAnotherNode.getAlreadyPicked()
                                     .getWorker()).isEqualTo(capturingWorker);

        var anotherIdx = newIndex(24, 100);
        var anotherIdxSameNode = registry.pickUp(anotherIdx, node);
        assertThat(anotherIdxSameNode.hasSession()).isTrue();
        var anotherCapturingWorker = anotherIdxSameNode.getSession()
                                                       .getWorker();
        assertThat(anotherIdxSameNode.getSession()
                                     .getIndex()).isEqualTo(anotherIdx);

        var anotherIdxAnotherNode = registry.pickUp(anotherIdx, newNode());
        assertThat(anotherIdxAnotherNode.hasSession()).isFalse();
        assertThat(sameIdxAnotherNode.getAlreadyPicked()
                                     .getWorker()).isEqualTo(anotherCapturingWorker);

    }

    @Test
    @DisplayName("complete the shard session (once a worker assigned) and make it available for picking up")
    void completeSessionAndMakeItAvailable() {
        var outcome = registry.pickUp(index, node);
        assertThat(outcome.hasSession()).isTrue();

        var whenPickedFirst = readSingleRecord(index).getWhenLastPicked();
        var session = outcome.getSession();
        registry.release(session);

        var completedRecord = readSingleRecord(index);
        assertThat(completedRecord.hasWorker()).isFalse();

        var anotherNode = newNode();
        var anotherOutcome = registry.pickUp(index, anotherNode);
        assertThat(anotherOutcome.hasSession()).isTrue();

        var secondSessionRecord = readSingleRecord(index);
        assertThat(secondSessionRecord.getWorker().getNodeId()).isEqualTo(anotherNode);

        var whenPickedSecond = secondSessionRecord.getWhenLastPicked();
        assertThat(Timestamps.compare(whenPickedFirst, whenPickedSecond)).isLessThan(0);
    }

    @Test
    @DisplayName("not accept `null` values in public API methods")
    void notAcceptNulls() {
        new NullPointerTester()
                .setDefault(NodeId.class, newNode())
                .setDefault(ShardIndex.class, newIndex(4, 5))
                .setDefault(ShardSessionRecord.class, ShardSessionRecord.getDefaultInstance())
                .testAllPublicInstanceMethods(registry);
    }

    private ShardSessionRecord readSingleRecord(ShardIndex index) {
        var record = registry.storage().read(index);
        assertThat(record).isPresent();
        return record.get();
    }

    private static NodeId newNode() {
        return NodeId.newBuilder()
                .setValue(newUuid())
                .build();
    }
}
