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

import com.google.cloud.datastore.Key;
import com.google.common.testing.NullPointerTester;
import io.spine.server.storage.datastore.Kind;
import io.spine.test.storage.StgProject;
import io.spine.testing.UtilityClassTest;
import io.spine.testing.server.storage.datastore.EmulatorTest;
import io.spine.testing.server.storage.datastore.TestDatastoreStorageFactory;
import io.spine.type.TypeName;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

@DisplayName("`Entities` should")
@EmulatorTest
final class EntitiesTest extends UtilityClassTest<Entities> {

    EntitiesTest() {
        super(Entities.class);
    }

    @Override
    protected void configure(NullPointerTester tester) {
        super.configure(tester);
        tester.setDefault(Key.class, someKey());
    }

    private static Key someKey() {
        var kind = Kind.of(EntitiesTest.class.getName());
        return TestDatastoreStorageFactory
                .local()
                .newDatastoreWrapper(false)
                .keyFactory(kind)
                .newKey(42);
    }

    @Test
    @DisplayName("retrieve default message instance for `null` entity")
    void testNull() {
        var typeName = TypeName.from(StgProject.getDescriptor());
        var expected = StgProject.getDefaultInstance();
        StgProject actual = Entities.toMessage(null, typeName);

        assertEquals(expected, actual);
    }
}
