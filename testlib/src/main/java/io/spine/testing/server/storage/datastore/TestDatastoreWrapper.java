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
import com.google.cloud.datastore.DatastoreException;
import com.google.cloud.datastore.Entity;
import com.google.cloud.datastore.KeyFactory;
import com.google.cloud.datastore.Query;
import com.google.cloud.datastore.StructuredQuery;
import com.google.common.annotations.VisibleForTesting;
import io.spine.server.storage.datastore.DatastoreWrapper;
import io.spine.server.storage.datastore.Kind;
import io.spine.server.storage.datastore.tenant.NamespaceSupplier;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import static com.google.common.base.Preconditions.checkNotNull;
import static com.google.common.collect.Lists.newArrayList;
import static com.google.common.util.concurrent.Uninterruptibles.sleepUninterruptibly;
import static io.spine.util.Exceptions.newIllegalStateException;
import static java.util.Collections.synchronizedList;
import static java.util.concurrent.TimeUnit.MILLISECONDS;

/**
 * Custom extension of the {@link DatastoreWrapper} for the integration testing.
 *
 * @see TestDatastoreStorageFactory
 */
public class TestDatastoreWrapper extends DatastoreWrapper {

    /**
     * Default time to wait before each read operation to ensure the data is consistent.
     *
     * <p>NOTE: enabled only if {@link #waitForConsistency} is {@code true}.
     */
    private static final int CONSISTENCY_AWAIT_TIME_MS = 10;
    private static final int CONSISTENCY_AWAIT_ITERATIONS = 20;

    /**
     * Due to eventual consistency, {@linkplain #dropTable(Kind) is performed iteratively until
     * the table has no records}.
     *
     * <p>This constant represents the maximum number of cleanup attempts before the execution
     * is continued.
     */
    private static final int MAX_CLEANUP_ATTEMPTS = 5;

    private static final Collection<Kind> kindsCache = synchronizedList(new ArrayList<>());

    private final boolean waitForConsistency;

    protected TestDatastoreWrapper(Datastore datastore, boolean waitForConsistency) {
        super(datastore, NamespaceSupplier.singleTenant());
        this.waitForConsistency = waitForConsistency;
    }

    /**
     * Wraps a given Datastore.
     *
     * <p>The {@code waitForConsistency} parameter allows to add a delay to each write operation to
     * compensate for the eventual consistency of the storage.
     *
     * <p>The {@code waitForConsistency} parameter should usually be set to {@code false} when
     * working with a local Datastore emulator.
     */
    public static TestDatastoreWrapper wrap(Datastore datastore, boolean waitForConsistency) {
        checkNotNull(datastore);
        return new TestDatastoreWrapper(datastore, waitForConsistency);
    }

    @Override
    public KeyFactory keyFactory(Kind kind) {
        checkNotNull(kind);
        kindsCache.add(kind);
        return super.keyFactory(kind);
    }

    @Override
    public void createOrUpdate(Entity entity) {
        super.createOrUpdate(entity);
        waitForConsistency();
    }

    @Override
    public void create(Entity entity) throws DatastoreException {
        super.create(entity);
        waitForConsistency();
    }

    @Override
    public void update(Entity entity) throws DatastoreException {
        super.update(entity);
        waitForConsistency();
    }

    @Override
    protected void dropTable(Kind table) {
        if (!waitForConsistency) {
            super.dropTable(table);
        } else {
            dropTableConsistently(table);
        }
    }

    private void dropTableConsistently(Kind table) {
        Integer remainingEntityCount = null;
        var cleanupAttempts = 0;

        while ((remainingEntityCount == null
                || remainingEntityCount > 0)
                && cleanupAttempts < MAX_CLEANUP_ATTEMPTS) {

            // sleep in between the cleanup attempts.
            if (cleanupAttempts > 0) {
                sleepUninterruptibly(CONSISTENCY_AWAIT_TIME_MS, MILLISECONDS);
            }

            StructuredQuery<Entity> query = Query.newEntityQueryBuilder()
                                                 .setKind(table.value())
                                                 .build();
            List<Entity> entities = newArrayList(read(query));
            remainingEntityCount = entities.size();

            if (remainingEntityCount > 0) {
                deleteEntities(entities);
                cleanupAttempts++;
            }
        }

        if (cleanupAttempts >= MAX_CLEANUP_ATTEMPTS) {
            throw newIllegalStateException(
                    "Cannot cleanup the table: %s. Remaining entity count is %d",
                    table, remainingEntityCount);
        }
    }

    private void waitForConsistency() {
        if (!waitForConsistency) {
            logger().atDebug()
                    .log(() -> "Waiting for consistency is not required.");
            return;
        }
        logger().atDebug()
                .log(() -> "Waiting for data consistency to establish.");

        doWaitForConsistency();
    }

    @VisibleForTesting
    protected void doWaitForConsistency() {
        for (var awaitCycle = 0; awaitCycle < CONSISTENCY_AWAIT_ITERATIONS; awaitCycle++) {
            sleepUninterruptibly(CONSISTENCY_AWAIT_TIME_MS, MILLISECONDS);
        }
    }

    /**
     * Deletes all records from the datastore.
     */
    public void dropAllTables() {
        logger().atDebug()
                .log(() -> "Dropping all tables...");
        for (var kind : kindsCache) {
            dropTable(kind);
        }

        kindsCache.clear();
    }
}
