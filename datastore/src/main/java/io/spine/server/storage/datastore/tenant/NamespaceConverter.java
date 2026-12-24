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

package io.spine.server.storage.datastore.tenant;

import com.google.common.base.Converter;
import com.google.errorprone.annotations.Immutable;
import io.spine.annotation.SPI;
import io.spine.core.TenantId;

import static com.google.common.base.Preconditions.checkNotNull;

/**
 * A {@link Converter} for {@link TenantId} and the string Datastore namespace.
 *
 * <p>Define this converter in case if there is a need to override
 * the {@linkplain Namespace default conversion behavior}.
 *
 * <p>The implementation of the conversion must be commutative, meaning that the restored
 * {@link TenantId} values should be {@linkplain TenantId#equals(Object) equal} to the initial.
 *
 * @see Namespace
 */
@SPI
@Immutable
public abstract class NamespaceConverter extends Converter<String, TenantId> {

    /**
     * The value returned by a converted when it encounters a Datastore namespace which does not
     * represent a tenant ID.
     */
    public static final TenantId NOT_A_TENANT = TenantId.getDefaultInstance();

    @Override
    protected final TenantId doForward(String s) {
        checkNotNull(s);
        return toTenantId(s);
    }

    @Override
    protected final String doBackward(TenantId tenantId) {
        checkNotNull(tenantId);
        return toString(tenantId);
    }

    /**
     * Converts the given {@link TenantId} into a string representing a Datastore namespace.
     */
    protected abstract String toString(TenantId tenantId);

    /**
     * Converts the given string representing a Datastore namespace into a {@link TenantId}.
     *
     * <p>If the given namespace does not represent a tenant, as defined by the internal rules of
     * this converter, returns {@link #NOT_A_TENANT}.
     */
    protected abstract TenantId toTenantId(String namespace);
}
