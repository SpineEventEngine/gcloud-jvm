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

import com.google.cloud.datastore.Blob;
import com.google.cloud.datastore.BlobValue;
import com.google.cloud.datastore.Entity;
import com.google.cloud.datastore.Key;
import com.google.protobuf.Any;
import com.google.protobuf.ByteString;
import com.google.protobuf.Message;
import io.spine.protobuf.Messages;
import io.spine.type.TypeName;
import io.spine.type.TypeUrl;
import org.jspecify.annotations.Nullable;

import java.util.function.Function;

import static com.google.common.base.Preconditions.checkNotNull;
import static io.spine.protobuf.AnyPacker.TYPE_URL_PREFIX;
import static io.spine.protobuf.AnyPacker.TYPE_URL_SEPARATOR;
import static io.spine.protobuf.AnyPacker.unpack;

/**
 * Utility class for converting {@linkplain Message proto messages} into
 * {@linkplain Entity entities} and vise versa.
 */
public final class Entities {

    /**
     * The BLOB field of {@link Entity} storing the byte representation of {@code Any},
     * in turn being the packed Protobuf message.
     */
    private static final String bytes = "bytes";

    /** Prevent utility class instantiation. */
    private Entities() {
    }

    /**
     * Retrieves a message of given type, assignable from {@code Message}, from an {@link Entity}.
     *
     * <p>If passed {@link Entity} is {@code null}, a default instance for the given type
     * is returned.
     *
     * @param entity
     *         source {@link Entity} to get message form
     * @param type
     *         {@link TypeName} of required message
     * @param <M>
     *         required message type
     * @return message contained in the {@link Entity}
     */
    @SuppressWarnings({"unchecked", "TypeParameterUnusedInFormals"} /* Rely on caller. */)
    public static <M extends Message> M toMessage(@Nullable Entity entity, TypeName type) {
        checkNotNull(type);
        if (entity == null) {
            return defaultMessage(type);
        }
        var wrapped = toAny(entity, type);
        var result = (M) unpack(wrapped);
        return result;
    }

    /**
     * Retrieves a message of given type, assignable from {@code Message}, from an {@link Entity}.
     *
     * @deprecated Please use {@link #toMessage(Entity, TypeName)} instead,
     *         as {@code TypeUrl} is deprecated in favor of {@code TypeName}.
     */
    @Deprecated
    @SuppressWarnings("TypeParameterUnusedInFormals" /* Rely on caller. */)
    public static <M extends Message> M toMessage(@Nullable Entity entity, TypeUrl type) {
        checkNotNull(type);
        return toMessage(entity, type.typeName());
    }

    private static Any toAny(Entity entity, TypeName type) {
        var value = entity.getBlob(bytes);
        var valueBytes = ByteString.copyFrom(value.toByteArray());
        var result = Any.newBuilder()
                .setValue(valueBytes)
                .setTypeUrl(TYPE_URL_PREFIX + TYPE_URL_SEPARATOR + type.value())
                .build();
        return result;
    }

    /**
     * Retrieves a {@link Function} transforming {@linkplain Entity Entities} into
     * {@linkplain Message Messages} of the given type.
     *
     * @param type
     *         the desired type of the messages
     * @param <M>
     *         the compile-time type of the messages
     * @return a {@link Function} transforming {@linkplain Entity Entities} into
     *         {@linkplain Message Messages}
     */
    public static <M extends Message> Function<Entity, M> toMessage(TypeName type) {
        checkNotNull(type);
        return entity -> toMessage(entity, type);
    }

    /**
     * Retrieves a {@link Function} transforming {@linkplain Entity Entities} into
     * {@linkplain Message Messages} of the given type.
     *
     * @deprecated Please use {@link #toMessage(TypeName)} instead,
     *         as {@code TypeUrl} is deprecated in favor of {@code TypeName}.
     */
    @Deprecated
    public static <M extends Message> Function<Entity, M> toMessage(TypeUrl type) {
        checkNotNull(type);
        return toMessage(type.typeName());
    }

    /**
     * Generates an {@link Entity} with given {@link Key} and from given proto {@code Message}.
     *
     * @param message
     *         source of data to be put into the {@link Entity}
     * @param key
     *         instance of {@link Key} to be assigned to the {@link Entity}
     * @return new instance of {@link Entity} containing serialized proto message
     */
    public static Entity fromMessage(Message message, Key key) {
        var builder = builderFromMessage(message, key);
        var entity = builder.build();
        return entity;
    }

    /**
     * Creates an incomplete {@link com.google.datastore.v1.Entity.Builder} with given {@link Key}
     * and from the given proto {@code Message}.
     *
     * @param message
     *         source of data to be put into the {@link Entity}
     * @param key
     *         instance of {@link Key} to be assigned to the {@link Entity}
     * @return new instance of {@code Entity.Builder} containing serialized proto message
     */
    public static Entity.Builder builderFromMessage(Message message, Key key) {
        checkNotNull(message);
        checkNotNull(key);

        var messageBytes = message.toByteArray();
        var valueBlob = Blob.copyFrom(messageBytes);
        var blobValue = BlobValue.newBuilder(valueBlob)
                .setExcludeFromIndexes(true)
                .build();
        var builder = Entity.newBuilder(key)
                .set(bytes, blobValue);
        return builder;
    }

    @SuppressWarnings("TypeParameterUnusedInFormals" /* Rely on caller. */)
    private static <M extends Message> M defaultMessage(TypeName type) {
        Class<M> messageClass = type.toMessageClass();
        return Messages.getDefaultInstance(messageClass);
    }
}
