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

package io.spine.server.storage.datastore.record;

import com.google.protobuf.Timestamp;
import io.spine.server.storage.DelegatingRecordStorageTest;
import io.spine.server.storage.StorageFactory;
import io.spine.server.storage.datastore.BigDataTester;
import io.spine.server.storage.datastore.Kind;
import io.spine.test.storage.StgProject;
import io.spine.test.storage.StgProjectId;
import io.spine.testing.SlowTest;
import io.spine.testing.server.storage.datastore.EmulatorTest;
import io.spine.testing.server.storage.datastore.TestDatastoreStorageFactory;
import io.spine.type.TypeName;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static com.google.common.truth.Truth.assertThat;
import static io.spine.base.Identifier.newUuid;
import static io.spine.base.Time.currentTime;
import static io.spine.server.storage.given.GivenStorageProject.StgProjectColumns.due_date;
import static io.spine.server.storage.given.GivenStorageProject.StgProjectColumns.name;
import static io.spine.server.storage.given.GivenStorageProject.StgProjectColumns.status;
import static org.junit.jupiter.api.Assertions.assertEquals;

@DisplayName("`DsRecordStorage` should")
@EmulatorTest
final class DsRecordStorageTest extends DelegatingRecordStorageTest {

    private static final TestDatastoreStorageFactory datastoreFactory =
            TestDatastoreStorageFactory.local();

    @Override
    protected StorageFactory storageFactory() {
        return datastoreFactory;
    }

    @BeforeEach
    void setUp() {
        datastoreFactory.setUp();
    }

    @AfterEach
    void tearDown() {
        datastoreFactory.tearDown();
    }

    @SlowTest
    @Test
    @DisplayName("pass big data speed test")
    void testBigData() {
        // Default bulk size is 500 records - the maximum records that could be written within
        // one write operation
        long maxReadTime = 1000;
        long maxWriteTime = 9500;

        var storage = newStorage();

        BigDataTester.<StgProjectId, StgProject>newBuilder()
                .setEntryFactory(new BigDataTester.EntryFactory<>() {
                    @Override
                    public StgProjectId newId() {
                        return DsRecordStorageTest.this.newId();
                    }

                    @Override
                    public StgProject newRecord(StgProjectId id) {
                        return DsRecordStorageTest.this.newStorageRecord(id);
                    }
                })
                .setReadLimit(maxReadTime)
                .setWriteLimit(maxWriteTime)
                .build()
                .testBigDataOperations(storage);
    }

    @Test
    @DisplayName("persist entity columns beside the corresponding record")
    @SuppressWarnings("ProtoTimestampGetSecondsGetNano") /* Compares points in time.*/
    void testPersistColumns() {
        var id = newId();
        var project = newStorageRecord(id);
        var dueDate = Timestamp.newBuilder()
                .setSeconds(currentTime().getSeconds())
                .setNanos(704_001_875)
                .build();
        var expectedStatus = StgProject.Status.STARTED;
        var expectedName = newUuid();
        project = project
                .toBuilder()
                .setName(expectedName)
                .setDueDate(dueDate)
                .setStatus(expectedStatus)
                .build();
        storage().write(id, project);

        // Read Datastore Entity
        var datastore = datastoreFactory.newDatastoreWrapper(
                storage().isMultiTenant());
        var key = datastore.keyFor(Kind.of(StgProject.class), RecordId.ofEntityId(id));
        var readResult = datastore.read(key);
        assertThat(readResult).isPresent();
        var datastoreEntity = readResult.get();

        // Check entity record
        var recordType = TypeName.from(StgProject.getDescriptor());
        StgProject actualProject = Entities.toMessage(datastoreEntity, recordType);
        assertEquals(project, actualProject);

        // Check custom Columns
        assertEquals(expectedStatus.name(),
                     datastoreEntity.getString(status.name()
                                                     .value()));
        assertEquals(expectedName,
                     datastoreEntity.getString(name.name()
                                                   .value()));
        var actualDueDate =
                datastoreEntity.getTimestamp(due_date.name()
                                                     .value());
        assertEquals(dueDate.getSeconds(), actualDueDate.getSeconds());
        // The record keeps the exact time, while Datastore stores the column
        // precise only to the microsecond, rounding the rest down.
        assertEquals(704_001_000, actualDueDate.getNanos());
    }
}
