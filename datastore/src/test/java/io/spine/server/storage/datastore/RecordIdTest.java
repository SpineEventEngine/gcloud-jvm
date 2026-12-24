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

import io.spine.server.storage.datastore.record.RecordId;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static io.spine.base.Identifier.newUuid;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

@DisplayName("`RecordId` should")
class RecordIdTest {

    @Test
    @DisplayName("not accept empty `String` for identifier")
    void testEmpty() {
        assertThrows(IllegalArgumentException.class, () -> RecordId.of(""));
    }

    @Test
    @DisplayName("wrap non-empty `String` into record identifier")
    void testNonEmpty() {
        var idAsString = newUuid();
        var recordId = RecordId.of(idAsString);

        assertNotNull(recordId);
        assertEquals(idAsString, recordId.value());
    }
}
