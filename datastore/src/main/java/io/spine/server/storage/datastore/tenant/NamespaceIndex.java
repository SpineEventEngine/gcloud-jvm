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

import com.google.cloud.datastore.Datastore;
import com.google.cloud.datastore.DatastoreException;
import com.google.cloud.datastore.Entity;
import com.google.cloud.datastore.Key;
import com.google.cloud.datastore.KeyQuery;
import com.google.cloud.datastore.Query;
import com.google.common.base.Function;
import com.google.common.collect.Iterators;
import io.spine.base.Time;
import io.spine.core.TenantId;
import io.spine.server.storage.datastore.Kind;
import io.spine.server.tenant.Tenant;
import io.spine.server.tenant.TenantIndex;
import io.spine.type.TypeName;
import org.jspecify.annotations.Nullable;

import javax.annotation.concurrent.ThreadSafe;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import static com.google.common.base.Preconditions.checkNotNull;
import static com.google.common.base.Preconditions.checkState;
import static io.spine.server.storage.datastore.record.Entities.fromMessage;
import static io.spine.server.storage.datastore.record.Entities.toMessage;
import static io.spine.server.storage.datastore.tenant.NamespaceConverter.NOT_A_TENANT;
import static java.util.Objects.requireNonNull;

/**
 * A DAO for the Datastore {@link Namespace Namespaces}.
 */
@ThreadSafe
final class NamespaceIndex implements TenantIndex {

    private static final Kind NAMESPACE_KIND = Kind.ofNamespace();

    /**
     * The namespaces known to exist, either because they hold data,
     * or because their tenants were registered via this index.
     *
     * <p>The set only grows, and is safe to access concurrently. This way, the lookups of
     * the known tenants never wait for a query to Datastore.
     */
    private final Set<Namespace> cache = ConcurrentHashMap.newKeySet();

    /**
     * The tenants known to be registered, by their namespaces.
     *
     * <p>Kept apart from the {@link #cache}, because a namespace found by a query may exist
     * only because of the data which can be deleted later. Also, the name of a namespace may not
     * be enough to tell the tenant, see {@link Namespace#isAmbiguous()}.
     */
    private final Map<Namespace, TenantId> owners = new ConcurrentHashMap<>();
    private final NamespaceQuery namespaceQuery;
    private final TenantRegistry registry;
    private final NamespaceConverterFactory converterFactory;
    private final boolean multitenant;

    NamespaceIndex(Datastore datastore, boolean multitenant, NamespaceConverterFactory converterFactory) {
        this(new DefaultNamespaceQuery(datastore),
             new DefaultTenantRegistry(datastore),
             multitenant,
             converterFactory
        );
    }

    NamespaceIndex(NamespaceQuery namespaceQuery,
                   TenantRegistry registry,
                   boolean multitenant,
                   NamespaceConverterFactory converterFactory) {
        this.namespaceQuery = checkNotNull(namespaceQuery);
        this.registry = checkNotNull(registry);
        this.converterFactory = checkNotNull(converterFactory);
        this.multitenant = multitenant;
    }

    /**
     * {@inheritDoc}
     *
     * <p>Stores a {@link Tenant} record in the namespace of the tenant, unless it is already there.
     * A Datastore namespace exists only while it has entities, so this record makes the tenant
     * visible to the other server nodes, and keeps it after a restart, even if the tenant
     * has no other data.
     *
     * @param id
     *         the ID to ensure
     * @throws IllegalStateException
     *         if another tenant is registered in the same namespace. This happens if the IDs of
     *         the tenants differ only in having {@code @} or {@code -at-}. Such tenants would
     *         share their data.
     */
    @Override
    public void keep(TenantId id) {
        checkNotNull(id);
        var namespace = namespaceOf(id);
        var owner = owners.get(namespace);
        if (owner == null) {
            owner = registry.register(id, namespace);
            owners.put(namespace, owner);
            cache.add(namespace);
        }
        checkState(owner.equals(id),
                   "Cannot register the tenant `%s`: its namespace `%s` belongs to the tenant" +
                           " `%s`.",
                   id, namespace, owner);
    }

    /**
     * {@inheritDoc}
     *
     * <p>Answers from the in-memory cache of the known namespaces. If the namespace of the tenant
     * is not there, queries Datastore for the existing namespaces.
     *
     * <p>If the namespace may correspond to several IDs, only the ID of the registered tenant is
     * accepted. If no tenant is registered in such a namespace, but it has data, any of these IDs
     * is accepted, because the data does not tell whose it is.
     *
     * <p>The cache never forgets a namespace. If a tenant was not
     * {@linkplain #keep(TenantId) registered}, and all its data is deleted, this index has
     * the tenant until the application restarts, while the other nodes may not have it.
     */
    @Override
    public boolean contains(TenantId id) {
        checkNotNull(id);
        var namespace = namespaceOf(id);
        if (!contains(namespace)) {
            return false;
        }
        var owner = ownerOf(namespace);
        return owner == null || owner.equals(id);
    }

    /**
     * Obtains the ID of the tenant registered in the given namespace.
     *
     * <p>Queries Datastore only if the tenant cannot be told by the name of the namespace.
     *
     * @return the ID, or {@code null} if the name of the namespace is enough to tell the tenant,
     *         or if no tenant is registered in the namespace
     */
    private @Nullable TenantId ownerOf(Namespace namespace) {
        var known = owners.get(namespace);
        if (known != null || !namespace.isAmbiguous()) {
            return known;
        }
        var stored = registry.find(namespace);
        if (stored != null) {
            owners.put(namespace, stored);
        }
        return stored;
    }

    private Namespace namespaceOf(TenantId id) {
        return Namespace.of(id, multitenant, converterFactory);
    }

    @Override
    public Set<TenantId> all() {
        fetchNamespaces();

        Set<TenantId> result = new HashSet<>(cache.size());
        for (var namespace : cache) {
            var tenantId = namespace.toTenantId();
            if (!NOT_A_TENANT.equals(tenantId)) {
                var owner = ownerOf(namespace);
                result.add(owner != null ? owner : tenantId);
            }
        }
        return result;
    }

    /**
     * Always returns {@code true}.
     *
     * <p>This index holds no closeable resources of its own, and its {@link #close()}
     * performs no action, so it is always considered open.
     */
    @Override
    public boolean isOpen() {
        return true;
    }

    /**
     * Performs no action.
     */
    @Override
    public void close() {
        // NOP
    }

    /**
     * Checks if the Datastore has the given {@linkplain Namespace}, i.e. there is at least one
     * {@linkplain Entity Entity} in this {@linkplain Namespace}.
     *
     * @param namespace
     *         the {@linkplain Namespace} to look for
     * @return {@code true} if there is at least one
     *         {@linkplain Entity Entity} in this {@linkplain Namespace} or the corresponding
     *         {@link TenantId} has been put into the index by a call to {@link #keep(TenantId)},
     *         {@code false} otherwise
     */
    boolean contains(Namespace namespace) {
        checkNotNull(namespace);

        if (namespace.value().isEmpty()) { // Default namespace, always exists
            return true;
        }

        if (cache.contains(namespace)) {
            return true;
        }
        fetchNamespaces();
        return cache.contains(namespace);
    }

    /**
     * Fetches the namespaces from the Datastore into the in-mem cache.
     */
    private void fetchNamespaces() {
        var unpacker = new NamespaceUnpacker(multitenant, converterFactory);
        var namespaces = Iterators.transform(namespaceQuery.run(), unpacker);

        // Never delete tenants, only add new ones.
        // The default namespace has no name, and is unpacked to `null`.
        Iterators.addAll(cache, Iterators.filter(namespaces, Objects::nonNull));
    }

    /**
     * A Datastore query retrieving all the existing namespaces in form of Datastore
     * {@link Key keys}.
     *
     * <p>The {@code name} field of the {@link Key keys} contains the Datastore namespace name.
     */
    public interface NamespaceQuery {

        /**
         * Runs the Datastore query.
         *
         * @return an {@link Iterator} of the Datastore {@link Key keys} representing
         *         the namespaces.
         */
        Iterator<Key> run();
    }

    /**
     * A default implementation of the {@link NamespaceQuery}.
     *
     * <p>Delegates to the Datastore {@link KeyQuery KeyQuery}.
     */
    private static class DefaultNamespaceQuery implements NamespaceQuery {

        private final Datastore datastore;

        private DefaultNamespaceQuery(Datastore datastore) {
            this.datastore = checkNotNull(datastore);
        }

        @Override
        public Iterator<Key> run() {
            Query<Key> query = Query.newKeyQueryBuilder()
                                    .setKind(NAMESPACE_KIND.value())
                                    .build();
            Iterator<Key> result = datastore.run(query);
            return result;
        }
    }

    /**
     * Stores the fact that the application has a tenant.
     */
    interface TenantRegistry {

        /**
         * Stores the tenant with the given ID in the given namespace.
         *
         * <p>Does nothing if the namespace already has a stored tenant.
         *
         * @return the ID of the tenant stored in the namespace, which differs from the given one
         *         if another tenant was stored there before
         */
        TenantId register(TenantId id, Namespace namespace);

        /**
         * Finds the ID of the tenant stored in the given namespace.
         *
         * @return the ID, or {@code null} if there is no stored tenant
         */
        @Nullable TenantId find(Namespace namespace);
    }

    /**
     * A default implementation of the {@link TenantRegistry}.
     *
     * <p>Stores one {@link Tenant} record in the namespace of each registered tenant.
     */
    private static class DefaultTenantRegistry implements TenantRegistry {

        private static final Kind TENANT_KIND = Kind.of(Tenant.class);
        private static final TypeName TENANT_TYPE = TypeName.of(Tenant.class);

        /**
         * The name of the key of the record, the same in each namespace, as a namespace
         * belongs to one tenant.
         */
        private static final String KEY_NAME = "tenant";

        /**
         * The reason for the failure to add an entity whose key is already taken.
         */
        private static final String ALREADY_EXISTS = "ALREADY_EXISTS";

        private final Datastore datastore;

        private DefaultTenantRegistry(Datastore datastore) {
            this.datastore = checkNotNull(datastore);
        }

        @Override
        public TenantId register(TenantId id, Namespace namespace) {
            var tenant = Tenant.newBuilder()
                    .setId(id)
                    .setWhenCreated(Time.currentTime())
                    .build();
            try {
                datastore.add(fromMessage(tenant, keyIn(namespace)));
                return id;
            } catch (DatastoreException e) {
                // Another node may have registered the tenant.
                if (!ALREADY_EXISTS.equals(e.getReason())) {
                    throw e;
                }
                var stored = find(namespace);
                if (stored == null) { // The record was deleted in the meantime.
                    throw e;
                }
                return stored;
            }
        }

        @Override
        public @Nullable TenantId find(Namespace namespace) {
            var entity = datastore.get(keyIn(namespace));
            if (entity == null) {
                return null;
            }
            Tenant tenant = toMessage(entity, TENANT_TYPE);
            return tenant.getId();
        }

        private Key keyIn(Namespace namespace) {
            return datastore.newKeyFactory()
                            .setNamespace(namespace.value())
                            .setKind(TENANT_KIND.value())
                            .newKey(KEY_NAME);
        }
    }

    /**
     * A function retrieving a {@link Namespace} from a given {@link Key}.
     */
    private static class NamespaceUnpacker implements Function<Key, Namespace> {

        private final boolean multitenant;
        private final NamespaceConverterFactory converterFactory;

        private NamespaceUnpacker(boolean multitenant,
                                  NamespaceConverterFactory factory) {
            this.multitenant = multitenant;
            converterFactory = factory;
        }

        /**
         * Retrieves a {@link Namespace} from a given {@link Key}.
         *
         * @param key
         *         a Datastore {@link Key} representing a Datastore namespace
         * @return the result of call to {@link Key#getName()} or {@code null} if the
         *         {@link Key} has no name (i.e. the namespace is default)
         */
        @Override
        public @Nullable Namespace apply(@Nullable Key key) {
            requireNonNull(key);
            return Namespace.fromNameOf(key, multitenant, converterFactory);
        }
    }
}
