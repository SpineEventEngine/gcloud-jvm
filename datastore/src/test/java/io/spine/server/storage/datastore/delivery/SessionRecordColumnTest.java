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

import io.spine.server.NodeId;
import io.spine.server.delivery.ShardSessionRecord;
import io.spine.server.delivery.WorkerId;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static com.google.common.truth.Truth.*;
import static io.spine.base.Identifier.newUuid;
import static io.spine.server.storage.datastore.given.TestShardIndex.newIndex;

@DisplayName("`SessionRecordColumn` should")
class SessionRecordColumnTest {

    @Nested
    @DisplayName("modify value of `worker` column when")
    class ModifyWorkerColumnWhen {

        private final NodeId initialNode = newNodeId();
        private final WorkerId initialWorker = newWorkerId(initialNode);
        private final String initialValue = columnValueFor(initialWorker);

        @Test
        @DisplayName("node changes")
        void nodeChanges() {
            var node = newNodeId();
            var worker = initialWorker
                    .toBuilder()
                    .setNodeId(node)
                    .build();
            var value = columnValueFor(worker);
            assertThat(value).isNotEqualTo(initialValue);
        }

        @Test
        @DisplayName("worker changes")
        void workerChanges() {
            var worker = newWorkerId(initialNode);
            var value = columnValueFor(worker);
            assertThat(value).isNotEqualTo(initialValue);
        }

        @Test
        @DisplayName("node and worker change")
        void nodeAndWorkerChanges() {
            var node = newNodeId();
            var worker = newWorkerId(node);
            var value = columnValueFor(worker);
            assertThat(value).isNotEqualTo(initialValue);
        }

        private NodeId newNodeId() {
            return NodeId
                    .newBuilder()
                    .setValue(newUuid())
                    .build();
        }

        private WorkerId newWorkerId(NodeId node) {
            return WorkerId
                    .newBuilder()
                    .setNodeId(node)
                    .setValue(newUuid())
                    .build();
        }

        @SuppressWarnings("ConstantConditions" /* We are not using a "material" record here. */)
        private String columnValueFor(WorkerId worker) {
            var session = ShardSessionRecord
                    .newBuilder()
                    .setIndex(newIndex(1, 15))
                    .setWorker(worker)
                    .build();
            return SessionRecordColumn.worker.valueIn(session);
        }
    }
}
