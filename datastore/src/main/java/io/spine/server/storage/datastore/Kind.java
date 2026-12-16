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

import com.google.protobuf.Descriptors.Descriptor;
import com.google.protobuf.Message;
import io.spine.annotation.Internal;
import io.spine.server.storage.StorageGroup;
import io.spine.type.TypeName;
import io.spine.type.TypeUrl;
import io.spine.value.StringTypeValue;

import java.io.Serial;

import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;
import static io.spine.util.Preconditions2.checkNotEmptyOrBlank;

/**
 * A data transfer object representing a Datastore
 * <a href="https://cloud.google.com/datastore/docs/concepts/entities#kinds_and_identifiers">kind</a>.
 */
public final class Kind extends StringTypeValue {

    @Serial
    private static final long serialVersionUID = 0L;

    private static final String INVALID_KIND_ERROR_MESSAGE =
            "Datastore kind cannot start with \"__\". See " +
                    "https://cloud.google.com/datastore/docs/concepts/entities#kinds_and_identifiers" +
                    " for more info.";
    private static final String FORBIDDEN_PREFIX = "__";

    private static final String NAMESPACE_KIND = "__namespace__";

    /**
     * The separator between the group name and the record type in the name of
     * a {@linkplain #of(Class, StorageGroup) grouped kind}.
     *
     * <p>The dash cannot occur in a Protobuf type name, which keeps grouped kinds
     * apart from the type-name-derived kinds of ungrouped storages. Note that this
     * separator deliberately differs from the {@code _} used by the JDBC storage
     * implementation, where table names are constrained to SQL identifiers.
     */
    private static final char GROUP_SEPARATOR = '-';

    private Kind(String value) {
        super(checkValidKind(value));
    }

    /**
     * Creates a new instance of {@code Kind} representing an ancillary Datastore kind.
     *
     * @param value
     *         the name of the {@code Kind}
     * @param ancillary
     *         the flag showing that the {@code Kind} is ancillary; must be set to {@code true}
     */
    private Kind(String value, boolean ancillary) {
        super(value);
        checkArgument(ancillary);
    }

    /**
     * Creates a new {@code Kind} using the passed {@code String}
     * as the {@code Kind}'s name.
     */
    public static Kind of(String value) {
        checkNotEmptyOrBlank(value);
        return new Kind(value);
    }

    /**
     * Creates a new {@code Kind} using the {@code TypeName} form of
     * the passed {@code TypeUrl} as the {@code Kind}'s name.
     *
     * @deprecated Please use {@link #of(TypeName)} instead, as {@code TypeUrl}
     *         is deprecated in favor of {@code TypeName}.
     */
    @Deprecated
    public static Kind of(TypeUrl typeUrl) {
        checkNotNull(typeUrl);
        return of(typeUrl.typeName());
    }

    /**
     * Creates a new {@code Kind} with the name equal to the type name
     * corresponding to the passed {@code Message} type.
     */
    public static Kind of(Class<? extends Message> recordType) {
        checkNotNull(recordType);
        return of(TypeName.of(recordType));
    }

    /**
     * Creates a new {@code Kind} for the records of the given type stored on behalf
     * of the given {@linkplain StorageGroup storage group}.
     *
     * <p>The name is composed of the group name and the simple name of the record type,
     * joined with a dash: e.g. {@code spine.test.storage.StgProject-Event}. Such a kind
     * tells a grouped storage — a per-entity history — apart from the ungrouped storage
     * of records of the same type, and from the same-typed histories of other
     * entity classes.
     *
     * <p>The dash cannot occur in a Protobuf type name, so a grouped kind never
     * collides with the kind of an ungrouped storage — which is a plain type name —
     * even when one type is named after another with a suffix, such as {@code Order}
     * and {@code Order_Event}.
     */
    public static Kind of(Class<? extends Message> recordType, StorageGroup group) {
        checkNotNull(recordType);
        checkNotNull(group);
        var name = group.getName() + GROUP_SEPARATOR + recordType.getSimpleName();
        return new Kind(name);
    }

    /**
     * Creates a new {@code Kind} with the name equal to the full name
     * of the passed {@code Descriptor}.
     */
    public static Kind of(Descriptor descriptor) {
        checkNotNull(descriptor);
        return new Kind(descriptor.getFullName());
    }

    /**
     * Creates a new {@code Kind} with the name equal to the type name
     * of the passed {@code Message} instance.
     */
    public static Kind of(Message record) {
        checkNotNull(record);
        return of(record.getDescriptorForType());
    }

    /**
     * Creates a new {@code Kind} naming it after the passed {@code TypeName}.
     */
    public static Kind of(TypeName typeName) {
        checkNotNull(typeName);
        return new Kind(typeName.value());
    }

    /**
     * Produces a {@code Kind} representing the Datastore namespace kind.
     */
    @Internal
    public static Kind ofNamespace() {
        return new Kind(NAMESPACE_KIND, true);
    }

    private static String checkValidKind(String kind) {
        checkNotNull(kind);
        checkArgument(!kind.startsWith(FORBIDDEN_PREFIX), INVALID_KIND_ERROR_MESSAGE);
        return kind;
    }
}
