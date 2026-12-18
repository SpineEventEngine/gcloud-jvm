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

import io.spine.server.entity.EntityRecord;
import io.spine.server.entity.storage.SpecScanner;
import io.spine.server.projection.Projection;
import io.spine.server.storage.RecordSpec;
import io.spine.test.storage.StgTask;
import io.spine.test.storage.StgTaskId;

/**
 * Provides {@link RecordSpec}s for tests.
 */
public final class TestRecordSpec {

    /**
     * Prevents this utility class from instantiation.
     */
    private TestRecordSpec() {
    }

    /**
     * Creates a new {@code RecordSpec} describing how instances of the {@link TaskView}
     * projection are stored.
     */
    public static RecordSpec<StgTaskId, EntityRecord> taskSpec() {
        return SpecScanner.scan(TaskView.class);
    }

    private static class TaskView
            extends Projection<StgTaskId, StgTask, StgTask.Builder> {
    }
}
