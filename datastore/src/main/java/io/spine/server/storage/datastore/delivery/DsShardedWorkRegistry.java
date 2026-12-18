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

package io.spine.server.storage.datastore.delivery;

import com.google.cloud.datastore.DatastoreException;
import com.google.protobuf.Duration;
import io.spine.logging.WithLogging;
import io.spine.server.ContextSpec;
import io.spine.server.NodeId;
import io.spine.server.delivery.AbstractWorkRegistry;
import io.spine.server.delivery.PickUpOutcome;
import io.spine.server.delivery.ShardIndex;
import io.spine.server.delivery.ShardSessionRecord;
import io.spine.server.delivery.WorkerId;
import io.spine.server.storage.datastore.DatastoreStorageFactory;

import java.util.Iterator;
import java.util.Optional;

import static com.google.common.base.Preconditions.checkNotNull;
import static io.spine.server.delivery.PickUpOutcomeMixin.alreadyPicked;
import static io.spine.server.delivery.PickUpOutcomeMixin.pickedUp;

/**
 * A {@link io.spine.server.delivery.ShardedWorkRegistry} based on the Google Datastore storage.
 *
 * <p>The sharded work is stored as {@link ShardSessionRecord}s in the Datastore. Each time
 * the session is {@linkplain #pickUp(ShardIndex, NodeId) picked up}, the corresponding
 * {@code Entity} in the Datastore is updated.
 *
 * <p>This storage uses transactions for read and write operations. It is also recommended using
 * this implementation with Cloud Firestore in Datastore mode, as it enforces serializable isolation
 * for transactions.
 */
public class DsShardedWorkRegistry extends AbstractWorkRegistry implements WithLogging {

    private final DsSessionStorage storage;

    /**
     * Creates an instance of registry using the {@link DatastoreStorageFactory} passed.
     *
     * <p>The storage initialized by this registry serves the records representing
     * the application-wide registry of server nodes and their respective shard deliveries.
     * Therefore, it is recommended to create this registry in scope of a single-tenant
     * system-internal Bounded Context.
     *
     * @param factory
     *         factory to create a record storage for the registry
     * @param context
     *         specification of the Bounded Context in which the created storage will reside
     */
    public DsShardedWorkRegistry(DatastoreStorageFactory factory, ContextSpec context) {
        super();
        checkNotNull(factory);
        this.storage = new DsSessionStorage(factory, context);
    }

    /**
     * {@inheritDoc}
     *
     * <p>The potential concurrent access to the same record is handled by using the Datastore
     * transaction mechanism. In case of any parallel executions of {@code pickUp} operation,
     * the one started earlier wins.
     */
    @Override
    public synchronized PickUpOutcome pickUp(ShardIndex index, NodeId node)
            throws DatastoreException {
        checkNotNull(index);
        checkNotNull(node);
        var worker = currentWorkerFor(node);
        var operation = new SetWorkerIfAbsent(index, worker);

        var updateResult = storage().updateTransactionally(index, operation);
        if (updateResult.isSuccessful()) {
            var updatedRecord = updateResult.value();
            return pickedUp(updatedRecord);
        } else {
            var preExistingRecord = updateResult.value();
            return alreadyPicked(preExistingRecord.getWorker(),
                                 preExistingRecord.getWhenLastPicked());
        }
    }

    @Override
    public void release(ShardSessionRecord session) {
        clearNode(session);
    }

    /**
     * {@inheritDoc}
     *
     * <p>This implementation uses an identifier of the current thread as a {@code WorkerId}.
     */
    @Override
    protected WorkerId currentWorkerFor(NodeId node) {
        var currentThread = Thread.currentThread().getId();
        var worker = WorkerId.newBuilder()
                .setNodeId(node)
                .setValue(String.valueOf(currentThread))
                .build();
        return worker;
    }

    @Override
    public synchronized Iterable<ShardIndex> releaseExpiredSessions(Duration inactivityPeriod) {
        return super.releaseExpiredSessions(inactivityPeriod);
    }

    @Override
    protected synchronized void clearNode(ShardSessionRecord session) {
        super.clearNode(session);
    }

    @Override
    protected Iterator<ShardSessionRecord> allRecords() {
        return storage().readAll();
    }

    @Override
    protected void write(ShardSessionRecord session) {
        storage().write(session);
    }

    @Override
    protected Optional<ShardSessionRecord> find(ShardIndex index) {
        var read = storage().read(index);
        return read;
    }

    /**
     * Obtains the session storage which persists the session records.
     */
    protected DsSessionStorage storage() {
        return storage;
    }
}
