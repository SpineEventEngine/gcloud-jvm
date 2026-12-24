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

package io.spine.testing.server.storage.datastore;

import com.google.cloud.datastore.Datastore;
import com.google.cloud.datastore.Value;
import com.google.common.collect.ImmutableSet;
import io.spine.annotation.Internal;
import io.spine.server.storage.ColumnMapping;
import io.spine.server.storage.datastore.DatastoreStorageFactory;
import io.spine.server.storage.datastore.DatastoreWrapper;

import java.util.Collection;
import java.util.concurrent.ConcurrentHashMap;

import static com.google.common.base.Preconditions.checkNotNull;
import static java.lang.String.format;

/**
 * A test implementation of the {@link DatastoreStorageFactory}.
 *
 * <p>Wraps the datastore with an instance of {@link TestDatastoreWrapper} and provides additional
 * clean up {@linkplain #tearDown() methods}.
 */
public class TestDatastoreStorageFactory extends DatastoreStorageFactory {

    /**
     * All the wrappers created by this factory.
     *
     * <p>Kept in a concurrent set: a storage — and so its wrapper — may be created
     * lazily on a delivery worker thread;
     * see {@code StorageFactory.createEntityStateHistoryStorage}.
     */
    private final Collection<DatastoreWrapper> allCreatedWrappers = ConcurrentHashMap.newKeySet();

    protected TestDatastoreStorageFactory(Datastore datastore) {
        super(newBuilderWithDefaults(datastore));
    }

    protected TestDatastoreStorageFactory(DatastoreStorageFactory.Builder builder) {
        super(builder);
    }

    protected TestDatastoreStorageFactory(Datastore datastore, ColumnMapping<Value<?>> mapping) {
        super(newBuilder()
                      .setDatastore(datastore)
                      .setColumnMapping(mapping)
        );
    }

    /**
     * Creates a new instance which works with a local Datastore emulator.
     *
     * <p>A shortcut for {@code basedOn(TestDatastores.local())}.
     */
    public static TestDatastoreStorageFactory local() {
        return basedOn(TestDatastores.local());
    }

    /**
     * Creates a new instance which works with a local Datastore emulator.
     *
     * <p>A shortcut for {@code basedOn(TestDatastores.local())}.
     */
    public static TestDatastoreStorageFactory local(ColumnMapping<Value<?>> mapping) {
        return basedOn(TestDatastores.local(), mapping);
    }

    /**
     * Creates a new factory instance which wraps the given Datastore.
     */
    @SuppressWarnings("WeakerAccess" /* Open for Spine users. */)
    public static TestDatastoreStorageFactory basedOn(Datastore datastore) {
        checkNotNull(datastore);
        return new TestDatastoreStorageFactory(datastore);
    }

    /**
     * Creates a new factory instance which wraps the given Datastore,
     * and uses the given column mapping.
     */
    private static TestDatastoreStorageFactory
    basedOn(Datastore datastore, ColumnMapping<Value<?>> mapping) {
        checkNotNull(datastore);
        return new TestDatastoreStorageFactory(datastore, mapping);
    }

    /**
     * Creates a new factory instance based
     * on the pre-configured builder of a {@code DatastoreStorageFactory}.
     */
    public static TestDatastoreStorageFactory basedOn(DatastoreStorageFactory.Builder builder) {
        checkNotNull(builder);
        return new TestDatastoreStorageFactory(builder);
    }

    @Internal
    @Override
    public DatastoreWrapper newDatastoreWrapper(boolean multitenant) {
        var wrapper = TestDatastoreWrapper.wrap(datastore(), false);
        allCreatedWrappers.add(wrapper);
        return wrapper;
    }

    @Override
    protected Iterable<DatastoreWrapper> wrappers() {
        return ImmutableSet.copyOf(allCreatedWrappers);
    }

    /**
     * Performs operations on setting up the local datastore.
     *
     * <p>By default is a NO-OP, but can be overridden.
     */
    public void setUp() {
        // NO-OP. See doc.
    }

    /**
     * Clears all data in the local Datastore.
     *
     * <p>May be effectively the same as {@link #clear()}.
     *
     * <p><b>NOTE</b>: does not stop the server but just deletes all records.
     *
     * <p>Equivalent to dropping all tables in an SQL-based storage.
     */
    public void tearDown() {
        clear();
    }

    /**
     * Clears all data in the Datastore.
     *
     * @see #tearDown()
     */
    public void clear() {
        var wrappers = wrappers();
        for (var wrapper : wrappers) {
            var datastore = (TestDatastoreWrapper) wrapper;
            try {
                datastore.dropAllTables();
            } catch (Throwable e) {
                logger().atError()
                        .withCause(e)
                        .log(() -> format("Unable to drop tables in Datastore `%s`.", datastore));
                throw new IllegalStateException(e);
            }
        }
    }
}
