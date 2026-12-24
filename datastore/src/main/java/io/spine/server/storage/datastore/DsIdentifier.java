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

import com.google.common.base.MoreObjects;
import io.spine.value.StringTypeValue;

import java.io.Serial;

/**
 * Abstract base for Datastore-related identifiers.
 */
public abstract class DsIdentifier extends StringTypeValue {

    @Serial
    private static final long serialVersionUID = 0L;

    protected DsIdentifier(String value) {
        super(value);
    }

    /**
     * {@inheritDoc}
     *
     * Overrides to declare the method as {@code final}.
     */
    @Override
    public final String value() {
        return super.value();
    }

    @Override
    @SuppressWarnings("DuplicateStringLiteralInspection")   /* Common term used. */
    public final String toString() {
        return MoreObjects.toStringHelper(this)
                          .add("value", value())
                          .toString();
    }
}
