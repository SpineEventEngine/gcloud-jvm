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

import com.google.cloud.datastore.Datastore;
import com.google.cloud.datastore.Value;
import com.google.common.annotations.VisibleForTesting;
import com.google.common.collect.Iterables;
import com.google.errorprone.annotations.CanIgnoreReturnValue;
import com.google.protobuf.Message;
import io.spine.annotation.Internal;
import io.spine.base.EntityState;
import io.spine.core.BoundedContextName;
import io.spine.logging.WithLogging;
import io.spine.server.Application;
import io.spine.server.ContextSpec;
import io.spine.server.delivery.InboxStorage;
import io.spine.server.storage.ColumnMapping;
import io.spine.server.storage.FrameworkRecords;
import io.spine.server.storage.RecordSpec;
import io.spine.server.storage.RecordStorage;
import io.spine.server.storage.Storage;
import io.spine.server.storage.StorageFactory;
import io.spine.server.storage.StorageGroup;
import io.spine.server.storage.datastore.config.CreateEntityStorage;
import io.spine.server.storage.datastore.config.CreateRecordStorage;
import io.spine.server.storage.datastore.config.CustomStorages;
import io.spine.server.storage.datastore.config.DsColumnMapping;
import io.spine.server.storage.datastore.config.FrameworkColumnMapping;
import io.spine.server.storage.datastore.config.RecordLayout;
import io.spine.server.storage.datastore.config.RecordLayouts;
import io.spine.server.storage.datastore.config.StorageConfiguration;
import io.spine.server.storage.datastore.config.TxSettings;
import io.spine.server.storage.datastore.record.DsEntitySpec;
import io.spine.server.storage.datastore.record.DsRecordStorage;
import io.spine.server.storage.datastore.tenant.DatastoreTenants;
import io.spine.server.storage.datastore.tenant.NamespaceConverter;
import io.spine.server.storage.datastore.tenant.NamespaceSupplier;
import io.spine.server.storage.datastore.tenant.NamespaceConverterFactory;
import io.spine.server.storage.datastore.tenant.PrefixedNamespaceConverterFactory;
import io.spine.server.tenant.TenantIndex;
import org.checkerframework.checker.nullness.qual.MonotonicNonNull;
import org.jspecify.annotations.Nullable;

import java.util.Map;

import static com.google.common.base.Preconditions.checkNotNull;
import static com.google.common.base.Preconditions.checkState;
import static com.google.common.base.Strings.nullToEmpty;
import static com.google.common.collect.Maps.newConcurrentMap;
import static io.spine.server.storage.datastore.DatastoreWrapper.wrap;
import static io.spine.server.storage.datastore.config.TxSetting.enabled;

/**
 * Creates {@link Storage}s based on {@link Datastore}.
 *
 * <p>As a convenience API, provides an ability to configure an {@link Application}
 * with the {@link TenantIndex} specific to the instance of {@code Datastore} configured for this
 * factory.
 *
 * <p>As per design intention of {@link StorageFactory}, by default all storages created by
 * this factory delegate the execution to instances of a pre-configured {@link DsRecordStorage}.
 *
 * @see DatastoreStorageFactory#configureTenantIndex(Application.Builder)
 */
public class DatastoreStorageFactory implements StorageFactory, WithLogging {

    private final Datastore datastore;

    /**
     * Cached instances of datastore wrappers per {@code ContextSpec}.
     *
     * <p>The repeated calls of the methods of this factory should refer to the same instance of
     * the wrapped {@code Datastore}. Then the storage configuration for the repositories
     * of the same {@code BoundedContext} is consistent.
     */
    private final Map<ContextSpec, DatastoreWrapper> contextWrappers = newConcurrentMap();

    /**
     * Cached instances of datastore wrappers initialized for system components, such as
     * a {@code DatastoreWrapper} used in the {@link io.spine.server.delivery.Delivery
     * Delivery}-specific {@link InboxStorage}.
     *
     * <p>The repeated calls of the methods of this factory should refer to the same instance of
     * the wrapped {@code Datastore} per class of the target {@code Storage}.
     */
    private final
    Map<Class<? extends Storage<?, ?>>, DatastoreWrapper> sysWrappers = newConcurrentMap();

    /**
     * The mapping of the values from the Java type system to the types native to Datastore.
     *
     * <p>Applies to the records of the application, but not to the records that
     * {@link FrameworkRecords} tells apart as those of the framework.
     */
    private final ColumnMapping<Value<?>> columnMapping;

    /**
     * A factory of {@link io.spine.server.storage.datastore.tenant.Namespace} converters.
     */
    private final NamespaceConverterFactory converterFactory;

    /**
     * The settings of transactional behavior per each stored record type.
     */
    private final TxSettings txSettings;

    /**
     * The set of functions producing custom storage implementations, if set by library end-users.
     */
    private final CustomStorages customStorages;

    /**
     * Layouts of records stored as Datastore Entities, per stored record type.
     */
    private final RecordLayouts recordLayouts;

    protected DatastoreStorageFactory(Builder builder) {
        this.columnMapping = builder.columnMapping;
        this.datastore = builder.datastore;
        this.converterFactory = builder.effectiveConverterFactory();
        this.txSettings = builder.txSettings.build();
        this.customStorages = builder.customStorages.build();
        this.recordLayouts = builder.layouts.build();
    }

    /**
     * Configures the passed builder of an {@link Application} with the {@link TenantIndex}
     * built on top of the {@code Datastore} specific to this factory instance.
     *
     * <p>All multi-tenant Bounded Contexts of the application share this index.
     * An application that has only single-tenant contexts does not need it.
     *
     * <p>The application serves only the requests of the tenants present in the index.
     * The index has a tenant if Datastore holds data of this tenant, or if the tenant
     * was registered with {@link TenantIndex#keep(io.spine.core.TenantId) keep()}:
     * <pre>
     * {@code
     *     var builder = Application.newBuilder()
     *             .setServerEnvironment(environment)
     *             .add(contextBuilder);
     *     var application = storageFactory.configureTenantIndex(builder)
     *                                     .build();
     *
     *     // When the onboarding of a tenant is done:
     *     application.tenantIndex()
     *                .keep(tenantId);
     * }
     * </pre>
     *
     * @param builder
     *         the builder of the application to set the tenant index for
     * @return the same instance of the builder, but with the tenant index set
     */
    @CanIgnoreReturnValue
    public Application.Builder configureTenantIndex(Application.Builder builder) {
        checkNotNull(builder);
        var index = DatastoreTenants.index(datastore, converterFactory());
        builder.setTenantIndex(index);
        return builder;
    }

    /**
     * {@inheritDoc}
     *
     * <p>A storage belonging to a {@linkplain StorageGroup group} — a per-entity
     * history — is allocated a distinct {@linkplain Kind kind} composed of the group
     * name and the record type; see {@link Kind#of(Class, StorageGroup)}. A custom
     * kind — or an ancestor-child structure — for a grouped storage is set via
     * {@link Builder#organizeRecords(Class, Class, RecordLayout)}.
     *
     * <p>Single-type {@linkplain Builder#organizeRecords(Class, RecordLayout) record
     * layouts} and {@linkplain Builder#useRecordStorage(Class, Class, CreateRecordStorage)
     * custom storages} apply only to the storages outside any group: honoring either for
     * a grouped storage would conflate it with the ungrouped storage holding records
     * of the same type. The {@linkplain Builder#enableTransactions(Class) transactional
     * behavior}, being keyed by the source type of the record specification, applies
     * to grouped storages as well.
     */
    @Override
    public <I, R extends Message> RecordStorage<I, R>
    createRecordStorage(ContextSpec context,
                        RecordSpec<I, R> spec,
                        @Nullable StorageGroup group) {
        checkNotNull(context);
        checkNotNull(spec);
        var config = configurationWith(context, spec, group);
        if (group != null) {
            return new DsRecordStorage<>(config);
        }
        var custom = customStorages.find(spec);
        var result =
                custom.map(callback -> callback.apply(config))
                      .orElse(new DsRecordStorage<>(config));
        return result;
    }

    private <I, R extends Message>
    StorageConfiguration<I, R> configurationWith(ContextSpec context,
                                                 RecordSpec<I, R> spec,
                                                 @Nullable StorageGroup group) {
        var wrapper = wrapperFor(context);
        var behavior = txSettings.find(spec.sourceType());
        var layout = layoutFor(spec, group);
        var dsSpec = new DsEntitySpec<>(spec, layout);
        var configuration = StorageConfiguration.<I, R>newBuilder()
                .withDatastore(wrapper)
                .withTxSetting(behavior)
                .withContext(context)
                .withMapping(mappingFor(spec))
                .withRecordSpec(dsSpec)
                .build();
        return configuration;
    }

    /**
     * Returns the column mapping for the storage of the records described by the given
     * specification.
     *
     * <p>It is the mapping {@linkplain #columnMapping() set for this factory}, except for
     * the {@linkplain FrameworkRecords records of the framework}, which always use
     * {@link FrameworkColumnMapping}.
     */
    private ColumnMapping<Value<?>> mappingFor(RecordSpec<?, ?> spec) {
        if (FrameworkRecords.includes(spec)) {
            return new FrameworkColumnMapping();
        }
        return columnMapping;
    }

    /**
     * Chooses the Datastore Entity layout for the storage of the records described
     * by the given specification.
     *
     * <p>An ungrouped storage takes the layout configured for the source type of
     * the specification, defaulting to a flat one. A grouped storage takes the layout
     * {@linkplain Builder#organizeRecords(Class, Class, RecordLayout) registered for
     * the state and the record types of the storage}, defaulting to a flat layout
     * under the {@linkplain Kind#of(Class, StorageGroup) grouped kind}. Single-type
     * custom layouts never serve a grouped storage: keyed by the type alone,
     * they would conflate the group members.
     */
    private <I, R extends Message> RecordLayout<I, R>
    layoutFor(RecordSpec<I, R> spec, @Nullable StorageGroup group) {
        if (group == null) {
            return recordLayouts.find(spec.sourceType());
        }
        return recordLayouts.find(spec.recordType(), group);
    }

    /**
     * Returns the column mapping set for this factory.
     *
     * <p>It applies to the records of the application, but not to the records that
     * the framework stores for its own needs. Those always store {@code Timestamp}s as
     * the numbers of nanoseconds since the Unix epoch, in
     * {@link com.google.cloud.datastore.LongValue LongValue}s.
     */
    public final ColumnMapping<Value<?>> columnMapping() {
        return columnMapping;
    }

    /**
     * Returns the {@link NamespaceConverterFactory} configured for this factory.
     */
    @VisibleForTesting
    NamespaceConverterFactory namespaceConverterFactory() {
        return converterFactory;
    }

    private NamespaceSupplier createNamespaceSupplier(boolean multitenant) {
        var defaultNamespace = namespaceFromOptions();
        if (multitenant) {
            var factory = converterFactory();
            return NamespaceSupplier.multitenant(factory);
        } else {
            return NamespaceSupplier.singleTenant(defaultNamespace);
        }
    }

    private NamespaceConverterFactory converterFactory() {
        var defaultNamespace = namespaceFromOptions();
        return defaultNamespace.isEmpty()
               ? converterFactory
               : new PrefixedNamespaceConverterFactory(defaultNamespace, converterFactory);
    }

    private String namespaceFromOptions() {
        return nullToEmpty(datastore.getOptions()
                                    .getNamespace());
    }

    /**
     * Always returns {@code true}.
     *
     * <p>This factory holds no closeable resources of its own, and its {@link #close()}
     * performs no action, so the factory is always considered open.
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
     * Returns the currently known initialized {@code DatastoreWrapper}s.
     */
    @VisibleForTesting
    protected Iterable<DatastoreWrapper> wrappers() {
        return Iterables.concat(contextWrappers.values(), sysWrappers.values());
    }

    /**
     * Returns the instance of wrapped {@link Datastore}.
     */
    @VisibleForTesting
    protected Datastore datastore() {
        return datastore;
    }

    /**
     * Returns the instance of {@link DatastoreWrapper} based on the passed {@code ContextSpec}.
     *
     * <p>If there were no {@code DatastoreWrapper} instances created for the given context,
     * creates it.
     *
     * <p>The method is safe for concurrent invocation: a storage may be created lazily
     * on a delivery worker thread — see
     * {@link StorageFactory#createEntityStateHistoryStorage(ContextSpec, Class)}.
     */
    final DatastoreWrapper wrapperFor(ContextSpec spec) {
        return contextWrappers.computeIfAbsent(
                spec, (s) -> newDatastoreWrapper(s.isMultiTenant()));
    }

    /**
     * Creates a Datastore wrapper for system components,
     * such as {@link io.spine.server.delivery.Delivery Delivery}.
     *
     * @param targetStorage
     *         the storage to create a Datastore wrapper for
     * @param multitenant
     *         whether the wrapper should support multi-tenancy
     * @return a new instance of Datastore wrapper
     */
    @Internal
    public final DatastoreWrapper
    systemWrapperFor(Class<? extends Storage<?, ?>> targetStorage, boolean multitenant) {
        var wrapper = sysWrappers.computeIfAbsent(targetStorage, k -> newDatastoreWrapper(multitenant));
        return wrapper;
    }

    /**
     * Creates a new  instance of {@link DatastoreWrapper}.
     *
     * @param multitenant
     *         tells whether the created instance should support multi-tenancy
     */
    @Internal
    @VisibleForTesting
    protected DatastoreWrapper newDatastoreWrapper(boolean multitenant) {
        var supplier = createNamespaceSupplier(multitenant);
        return wrap(datastore, supplier);
    }

    /**
     * Creates new instance of {@code Builder}.
     */
    public static Builder newBuilder() {
        return new Builder();
    }

    /**
     * Creates a new instance of {@code Builder}, passing the {@code Datastore} to it, and
     * configuring the {@code Builder} instance with some default settings, such as
     * {@linkplain DsColumnMapping column mapping} and
     * {@linkplain NamespaceConverterFactory#defaults() namespace converter factory}.
     */
    @VisibleForTesting
    public static Builder newBuilderWithDefaults(Datastore datastore) {
        checkNotNull(datastore);
        var result = newBuilder()
                .setDatastore(datastore)
                .withDefaults();
        return result;
    }

    /**
     * A builder for the {@code DatastoreStorageFactory}.
     */
    public static class Builder {

        private static final String CONVERTER_OPTIONS_CONFLICT =
                "`setNamespaceConverter` and `setConverterFactory` are mutually exclusive; " +
                        "only one of them may be called.";

        private @MonotonicNonNull Datastore datastore = null;
        private @MonotonicNonNull ColumnMapping<Value<?>> columnMapping = null;
        private @Nullable NamespaceConverter namespaceConverter = null;
        private @Nullable NamespaceConverterFactory converterFactory = null;
        private final TxSettings.Builder txSettings = TxSettings.newBuilder();
        private final RecordLayouts.Builder layouts = RecordLayouts.newBuilder();
        private final CustomStorages.Builder customStorages = CustomStorages.newBuilder();

        /** Avoid direct initialization. */
        private Builder() {
        }

        /**
         * Assigns the {@link Datastore} to use for the storage interactions.
         *
         * <p>If the provided {@code Datastore} is configured with a namespace:
         * <ul>
         *     <li>resulting single-tenant storages will use the provided namespace;
         *     <li>resulting multitenant storages will concatenate the provided namespace with
         *         the tenant identifier. See {@link #setNamespaceConverter} for more configuration.
         * </ul>
         *
         * @return this instance of {@code Builder}
         */
        public Builder setDatastore(Datastore datastore) {
            this.datastore = checkNotNull(datastore);
            return this;
        }

        /**
         * Sets the {@link ColumnMapping} to use.
         *
         * <p>Default value is {@link DsColumnMapping}.
         *
         * <p>The mapping applies only to the records of the application. The records that
         * the framework stores for its own needs, such as the events and the inbox messages,
         * have their own mapping, which an application cannot change. {@link FrameworkRecords}
         * tells which records these are. That mapping stores {@code Timestamp}s as the numbers
         * of nanoseconds since the Unix epoch, in
         * {@link com.google.cloud.datastore.LongValue LongValue}s, as the framework needs their
         * full precision. For the columns of other types, it follows {@code DsColumnMapping}.
         *
         * @param columnMapping
         *         the storage rules for entity columns
         * @return this instance of {@code Builder}
         */
        @CanIgnoreReturnValue
        public Builder setColumnMapping(ColumnMapping<Value<?>> columnMapping) {
            this.columnMapping = checkNotNull(columnMapping);
            return this;
        }

        /**
         * Sets a {@link NamespaceConverter} for converting the Datastore namespaces and
         * the {@link io.spine.core.TenantId Tenant IDs} back and forth.
         *
         * <p>Setting this parameter is reasonable (but not required) only if the storage is
         * multitenant. Otherwise, the converter is not consulted.
         *
         * <p>This is a shorthand for supplying an {@link NamespaceConverterFactory} that returns the
         * same converter regardless of the multi-tenancy setting. To vary the converter by
         * multi-tenancy, use {@link #setConverterFactory(NamespaceConverterFactory)} instead. The two
         * methods are mutually exclusive.
         *
         * @param converter
         *         a custom converter for the Tenant IDs
         * @return this instance of {@code Builder}
         * @throws IllegalStateException
         *         if an {@link NamespaceConverterFactory} has already been set via
         *         {@link #setConverterFactory(NamespaceConverterFactory)}
         */
        @CanIgnoreReturnValue
        public Builder setNamespaceConverter(NamespaceConverter converter) {
            checkNotNull(converter);
            checkState(converterFactory == null, CONVERTER_OPTIONS_CONFLICT);
            this.namespaceConverter = converter;
            return this;
        }

        /**
         * Sets an {@link NamespaceConverterFactory} producing the {@link NamespaceConverter}s used to
         * convert the Datastore namespaces and the {@link io.spine.core.TenantId Tenant IDs}
         * back and forth.
         *
         * <p>Unlike {@link #setNamespaceConverter(NamespaceConverter)}, the factory is given the
         * multi-tenancy setting of the storage and may produce a different converter for
         * single-tenant and multi-tenant environments. The produced converter is consulted only
         * for multitenant storages.
         *
         * <p>If neither this method nor {@link #setNamespaceConverter(NamespaceConverter)} is
         * called, the {@linkplain NamespaceConverterFactory#defaults() default} factory is used.
         *
         * @param converterFactory
         *         a custom factory of the Tenant ID converters
         * @return this instance of {@code Builder}
         * @throws IllegalStateException
         *         if a {@link NamespaceConverter} has already been set via
         *         {@link #setNamespaceConverter(NamespaceConverter)}
         */
        @CanIgnoreReturnValue
        public Builder setConverterFactory(NamespaceConverterFactory converterFactory) {
            checkNotNull(converterFactory);
            checkState(namespaceConverter == null, CONVERTER_OPTIONS_CONFLICT);
            this.converterFactory = converterFactory;
            return this;
        }

        /**
         * Enables the transactional operations for the given type of stored records.
         *
         * @param recordType
         *         the stored type
         * @param <R>
         *         the stored type
         * @return this instance of {@code Builder}
         */
        @CanIgnoreReturnValue
        public <R extends Message> Builder enableTransactions(Class<R> recordType) {
            checkNotNull(recordType);
            txSettings.add(recordType, enabled());
            return this;
        }

        /**
         * Tells to use a custom function to create a record storage when this factory is
         * asked to provide a storage for a specified record type.
         *
         * <p>If the record type is an {@link io.spine.server.entity.Entity Entity} state,
         * please use {@link #useEntityStorage(Class, CreateEntityStorage)
         * useEntityStorage(entityStateType, CreateEntityStorage)}.
         *
         * @param id
         *         the type of identifiers of the stored records
         * @param record
         *         the stored type
         * @param callback
         *         a callback to create a custom storage
         * @param <I>
         *         the type of identifiers of stored records
         * @param <R>
         *         the stored type
         * @return this instance of {@code Builder}
         */
        @CanIgnoreReturnValue
        @SuppressWarnings("unused") /* `id` parameter used to set `I` value explicitly. */
        public <I, R extends Message>
        Builder useRecordStorage(Class<I> id, Class<R> record, CreateRecordStorage<I, R> callback) {
            checkNotNull(id);
            checkNotNull(record);
            checkNotNull(callback);
            customStorages.add(record, callback);
            return this;
        }

        /**
         * Tells to use a custom function to create a storage of Spine Entities when this factory is
         * asked to provide a storage for a specified entity type.
         *
         * <p>If the record type is not an {@link io.spine.server.entity.Entity Entity} state,
         * please use {@link #useRecordStorage(Class, Class, CreateRecordStorage)
         * useRecordStorage(idType, recordType, CreateRecordStorage)}.
         *
         * @param stateType
         *         the type of the stored Spine's Entity state
         * @param callback
         *         a callback to create a custom storage
         * @param <I>
         *         the type of identifiers of stored records
         * @param <S>
         *         the type of the stored Spine's Entity state
         * @return this instance of {@code Builder}
         */
        @CanIgnoreReturnValue
        public <I, S extends EntityState<I>>
        Builder useEntityStorage(Class<S> stateType, CreateEntityStorage<I> callback) {
            checkNotNull(stateType);
            checkNotNull(callback);
            customStorages.add(stateType, callback);
            return this;
        }

        /**
         * Specified the layout of Datastore Entities to use when operating with the records of
         * a particular type.
         *
         * <p>The layout applies only to the storages belonging to no
         * {@link StorageGroup StorageGroup}. A layout set for an entity state type
         * organizes the latest-state storage alone, never the history storages of
         * that entity; use {@link #organizeRecords(Class, Class, RecordLayout)}
         * to organize the grouped storages.
         *
         * @param recordType
         *         the type of stored records
         * @param layout
         *         the layout to use
         * @param <I>
         *         the type of record identifiers
         * @param <R>
         *         the type of stored records
         * @return this instance of {@code Builder}
         */
        @CanIgnoreReturnValue
        public <I, R extends Message>
        Builder organizeRecords(Class<R> recordType, RecordLayout<I, R> layout) {
            checkNotNull(recordType);
            checkNotNull(layout);
            layouts.add(recordType, layout);
            return this;
        }

        /**
         * Specifies the layout of Datastore Entities to use for the
         * {@linkplain StorageGroup grouped} storage serving the entities with
         * the specified state type — such as a per-entity history.
         *
         * <p>A grouped storage is addressed by the storage group — named by the framework
         * after the entity state type — paired with the type of the stored records.
         * For instance, for the entities with the {@code Project} state:
         *
         * <pre>
         * // The event journal of the `Project` entities:
         * builder.organizeRecords(Project.class, Event.class,
         *                         new FlatLayout&lt;&gt;(Kind.of("project_journal")));
         *
         * // The state history of the `Project` entities:
         * builder.organizeRecords(Project.class, EntityRecord.class,
         *                         new FlatLayout&lt;&gt;(Kind.of("project_state_history")));
         * </pre>
         *
         * <p>The layout previously set for the same grouped storage, if any,
         * is replaced with this call.
         *
         * <p>In case no custom layout is defined, a grouped storage takes a flat layout
         * under the kind {@linkplain Kind#of(Class, StorageGroup) composed of the group
         * name and the record type}.
         *
         * <p>It is the responsibility of callers to select a kind that does not collide
         * with the kinds of other storages, including the generated ones.
         *
         * @param stateType
         *         the type of the state of the entity served by the grouped storage
         * @param recordType
         *         the type of the records stored by the grouped storage
         * @param layout
         *         the layout to use
         * @param <S>
         *         the type of the entity state
         * @param <I>
         *         the type of record identifiers
         * @param <R>
         *         the type of the stored records
         * @return this instance of {@code Builder}
         */
        @CanIgnoreReturnValue
        public <S extends EntityState<?>, I, R extends Message>
        Builder organizeRecords(Class<S> stateType,
                                Class<R> recordType,
                                RecordLayout<I, R> layout) {
            checkNotNull(stateType);
            checkNotNull(recordType);
            checkNotNull(layout);
            layouts.add(stateType, recordType, layout);
            return this;
        }

        /**
         * Specifies the layout of Datastore Entities to use for the
         * {@linkplain StorageGroup grouped} storage serving the Bounded Context
         * with the given name and storing the records of the specified type —
         * such as the event store of the context. For instance:
         *
         * <pre>
         * // Storing the event log of the `Billing` context under a custom kind,
         * // instead of the derived `Billing-Event`:
         * builder.organizeRecords(BoundedContextNames.newName("Billing"), Event.class,
         *                         new FlatLayout&lt;&gt;(Kind.of("BillingJournal")));
         * </pre>
         *
         * <p>The grouped storage is addressed by the storage group — named by
         * the framework after the context, taking its name verbatim. To address
         * the storage of a System context, spell its name directly, e.g.
         * {@code BoundedContextNames.newName("Billing_System")}.
         *
         * <p>The layout previously set for the same grouped storage, if any,
         * is replaced with this call. The single-type
         * {@linkplain #organizeRecords(Class, RecordLayout) record layouts} never
         * apply to grouped storages.
         *
         * <p>In case no custom layout is defined, the grouped storage takes a flat
         * layout under the kind {@linkplain Kind#of(Class, StorageGroup) composed of
         * the group name and the record type}, e.g. {@code Billing-Event}.
         *
         * <p>It is the responsibility of callers to select a kind that does not collide
         * with the kinds of other storages, including the generated ones.
         *
         * @param context
         *         the name of the Bounded Context served by the grouped storage
         * @param recordType
         *         the type of the records stored by the grouped storage
         * @param layout
         *         the layout to use
         * @param <I>
         *         the type of record identifiers
         * @param <R>
         *         the type of the stored records
         * @return this instance of {@code Builder}
         */
        @CanIgnoreReturnValue
        public <I, R extends Message>
        Builder organizeRecords(BoundedContextName context,
                                Class<R> recordType,
                                RecordLayout<I, R> layout) {
            checkNotNull(context);
            checkNotNull(recordType);
            checkNotNull(layout);
            layouts.add(context, recordType, layout);
            return this;
        }

        /**
         * Creates a new instance of {@code DatastoreStorageFactory} with the passed parameters.
         *
         * <p>Precondition of a successful build is that the {@code datastore} field has been set.
         *
         * @return new instance of {@code DatastoreStorageFactory}
         */
        public DatastoreStorageFactory build() {
            checkNotNull(datastore);
            return new DatastoreStorageFactory(withDefaults());
        }

        @CanIgnoreReturnValue
        private Builder withDefaults() {
            setupMapping();
            return this;
        }

        /**
         * Returns the {@link NamespaceConverterFactory} to use, derived from the configured options.
         *
         * <p>A {@linkplain #setConverterFactory(NamespaceConverterFactory) factory set directly} takes
         * precedence; otherwise a {@linkplain #setNamespaceConverter(NamespaceConverter) namespace
         * converter}, if set, is wrapped into a factory; otherwise the
         * {@linkplain NamespaceConverterFactory#defaults() default} factory is used.
         */
        private NamespaceConverterFactory effectiveConverterFactory() {
            if (converterFactory != null) {
                return converterFactory;
            }
            if (namespaceConverter != null) {
                // Capture the converter in a local so the returned factory freezes the value
                // at build time, even if this `Builder` is later reused and reconfigured.
                var converter = namespaceConverter;
                return multitenant -> converter;
            }
            return NamespaceConverterFactory.defaults();
        }

        private void setupMapping() {
            if (columnMapping == null) {
                columnMapping = new DsColumnMapping();
            }
        }
    }
}
