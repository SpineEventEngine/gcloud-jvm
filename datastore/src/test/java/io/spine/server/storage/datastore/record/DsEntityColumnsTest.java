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

import io.spine.server.storage.datastore.record.given.DsEntityColumnsTestEnv.CustomMapping;
import io.spine.testing.server.storage.datastore.EmulatorTest;
import io.spine.testing.server.storage.datastore.TestDatastoreStorageFactory;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static com.google.common.truth.Truth.assertThat;
import static io.spine.server.storage.datastore.given.TestEnvironment.singleTenantSpec;
import static io.spine.server.storage.datastore.record.RecordId.ofEntityId;
import static io.spine.server.storage.datastore.record.given.DsEntityColumnsTestEnv.COLLEGE_CLS;
import static io.spine.server.storage.datastore.record.given.DsEntityColumnsTestEnv.COLLEGE_KIND;
import static io.spine.server.storage.datastore.record.given.DsEntityColumnsTestEnv.clearAdmission;
import static io.spine.server.storage.datastore.record.given.DsEntityColumnsTestEnv.futureFromNow;
import static io.spine.server.storage.datastore.record.given.DsEntityColumnsTestEnv.newCollege;
import static io.spine.server.storage.datastore.record.given.DsEntityColumnsTestEnv.newId;
import static io.spine.server.storage.datastore.record.given.DsEntityColumnsTestEnv.someVersion;
import static io.spine.server.storage.datastore.record.given.DsEntityColumnsTestEnv.writeAndReadDeadline;
import static io.spine.testing.server.storage.datastore.TestDatastoreStorageFactory.local;

@DisplayName("When dealing with `Entity` columns, `DsEntityRecordStorage` should")
@EmulatorTest
final class DsEntityColumnsTest {

    private static final TestDatastoreStorageFactory datastoreFactory = local(new CustomMapping());

    @Test
    @DisplayName("allow clearing the column values " +
            "if the column mapping used returns Datastore-specific `null` " +
            "for their values")
    void clearTimestampColumns() {
        var spec = singleTenantSpec();
        var storage = datastoreFactory.createEntityRecordStorage(spec, COLLEGE_CLS);
        var datastore = datastoreFactory.newDatastoreWrapper(false);

        var id = newId();
        var key = datastore.keyFor(COLLEGE_KIND, ofEntityId(id));
        var version = someVersion();

        var admissionDeadline = futureFromNow();
        var college = newCollege(id, admissionDeadline);

        var storedDeadline = writeAndReadDeadline(college, version, storage, datastore, key);
        assertThat(storedDeadline).isNotNull();

        var collegeNoAdmission = clearAdmission(college);
        var presumablyEmptyDeadline =
                writeAndReadDeadline(collegeNoAdmission, version, storage, datastore, key);
        assertThat(presumablyEmptyDeadline)
                .isNull();
    }
}
