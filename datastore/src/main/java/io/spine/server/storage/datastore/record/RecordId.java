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

import io.spine.server.storage.datastore.DsIdentifier;
import io.spine.string.Stringifiers;

import java.io.Serial;

import static com.google.common.base.Preconditions.checkArgument;

/**
 * A wrapper type for the {@code String}-based record identifiers in Datastore.
 */
public final class RecordId extends DsIdentifier {

    @Serial
    private static final long serialVersionUID = 0L;

    /**
     * Creates a new {@code RecordId} for the given {@code value}.
     *
     * @param value
     *         the identity as {@code String} to wrap into an identifier
     */
    public RecordId(String value) {
        super(value);
    }

    public static RecordId of(String value) {
        checkArgument(!value.isEmpty());
        return new RecordId(value);
    }

    /**
     * Creates an instance of {@code RecordId} for a
     * given {@link io.spine.server.entity.Entity} identifier.
     *
     * @param id
     *         an identifier of an {@code Entity}
     * @return the Datastore record identifier
     */
    public static RecordId ofEntityId(Object id) {
        var idAsString = Stringifiers.toString(id);
        return of(idAsString);
    }
}
