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
import io.spine.server.aggregate.Aggregate;
import io.spine.server.entity.EntityRecord;
import io.spine.server.entity.storage.SpecScanner;
import io.spine.server.projection.Projection;
import io.spine.server.storage.RecordSpec;
import io.spine.server.storage.datastore.DatastoreStorageFactory;
import io.spine.test.datastore.College;
import io.spine.test.datastore.CollegeId;
import io.spine.test.storage.StgProject;
import io.spine.test.storage.StgProjectId;

import static com.google.common.base.Preconditions.checkNotNull;

/**
 * Test environment for {@link io.spine.server.storage.datastore.DatastoreStorageFactoryTest}.
 */
public final class DatastoreStorageFactoryTestEnv {

    /**
     * Prevents this test environment from instantiating.
     */
    private DatastoreStorageFactoryTestEnv() {
    }

    /**
     * Creates a new {@code DatastoreStorageFactory} with its default settings by wrapping the given
     * {@code Datastore} instance.
     */
    public static DatastoreStorageFactory factoryFor(Datastore datastore) {
        checkNotNull(datastore);
        return DatastoreStorageFactory.newBuilder()
                .setDatastore(datastore)
                .build();
    }

    public static class StgProjectAggregate
            extends Aggregate<StgProjectId, StgProject, StgProject.Builder> {

        public static RecordSpec<StgProjectId, EntityRecord> spec() {
            return SpecScanner.scan(StgProjectAggregate.class);
        }
    }

    public static class CollegeProjection
            extends Projection<CollegeId, College, College.Builder> {
    }
}
