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

package io.spine.testing.server.storage.datastore.given;

import com.google.cloud.datastore.Entity;
import com.google.cloud.datastore.Key;
import io.spine.server.storage.datastore.DatastoreWrapper;
import io.spine.server.storage.datastore.Kind;

public final class AnEntity {

    private static final Kind ENTITY_KIND = Kind.of("the-entity-kind");

    /** Prevents instantiation of this test env class. */
    private AnEntity() {
    }

    public static Entity withKeyCreatedBy(DatastoreWrapper wrapper) {
        var key = keyCreatedBy(wrapper);
        var entity = withKey(key);
        return entity;
    }

    private static Entity withKey(Key key) {
        var entity = Entity.newBuilder(key)
                           .build();
        return entity;
    }

    private static Key keyCreatedBy(DatastoreWrapper wrapper) {
        var keyFactory = wrapper.keyFactory(ENTITY_KIND);
        var someId = 151;
        var key = keyFactory.newKey(someId);
        return key;
    }
}
