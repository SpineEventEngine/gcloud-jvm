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

import com.google.common.base.Throwables;
import com.google.protobuf.Message;
import io.spine.logging.WithLogging;
import io.spine.server.storage.RecordStorage;
import io.spine.server.storage.RecordStorageUnderTest;

import java.util.ArrayList;
import java.util.Collection;

import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;
import static com.google.common.collect.Iterators.size;
import static java.lang.String.format;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.fail;

/**
 * A test utility that checks that the data read/write operations perform well (i.e. execute within
 * the specified time limit) upon a big amount of records.
 *
 * <p>The default count of records is {@link #DEFAULT_BULK_SIZE}.
 * Use {@link Builder#setBulkSize(int)} to modify this number.
 *
 * <p>Note: the operations expected to be executed upon the whole bulk of records, not each record
 * separately.
 *
 * <p>The test suits based on this utility are not expected to check if the read records match
 * those that were written or not. Instead, they should just check the time consumed by
 * the operations and the consistency of the data (i.e. count of the records written and read).
 *
 * @param <I>
 *         the type of the ID in the tested {@link RecordStorage}
 * @param <R>
 *         the type of the records served by the {@code RecordStorage} under test
 */
public final class BigDataTester<I, R extends Message> implements WithLogging {

    private static final int DEFAULT_BULK_SIZE = 500;

    private final int bulkSize;
    private final EntryFactory<I, R> entryFactory;
    private final long writeMillisLimit;
    private final long readMillisLimit;

    private BigDataTester(Builder<I, R> builder) {
        this.bulkSize = builder.bulkSize;
        this.entryFactory = builder.entryFactory;
        this.writeMillisLimit = builder.writeMillisLimit;
        this.readMillisLimit = builder.readMillisLimit;
    }

    /**
     * Creates a new {@code Builder} for this test utility.
     *
     * @param <I>
     *         the type of the ID in the tested {@link RecordStorage}
     * @param <R>
     *         the type of the records served by the {@code RecordStorage} under test
     * @return a new instance of {@code Builder}
     */
    public static <I, R extends Message> Builder<I, R> newBuilder() {
        return new Builder<>();
    }

    /**
     * Performs the actual check.
     *
     * <p>The execution flow is as follows:
     * <ol>
     *     <li>Produce the records with the given {@link EntryFactory}.
     *     <li>Measure the time of the {@linkplain RecordStorage#writeAll(Iterable) bulk write}.
     *     <li>Fail if the time is over the specified limit.
     *     <li>Wait 1 second to ensure the Datastore has established the data consistency.
     *     <li>Measure the time of the {@linkplain RecordStorage#readAll()  bulk read}.
     *     <li>Fail if the time is over the specified limit.
     *     <li>Check the count of the records written and read is equal.
     * </ol>
     *
     * <p>This method performs {@code debug} logging of the measure results. To see the log, run
     * the tests with {@code debug} logging.
     */
    public void testBigDataOperations(RecordStorageUnderTest<I, R> storage) {
        checkNotNull(storage);
        Collection<R> records = new ArrayList<>(bulkSize);
        for (var i = 0; i < bulkSize; i++) {
            var id = entryFactory.newId();
            records.add(entryFactory.newRecord(id));
        }

        var writeStart = System.currentTimeMillis();
        storage.writeBatch(records);
        var writeEnd = System.currentTimeMillis();

        var writeTime = writeEnd - writeStart;
        if (writeTime > writeMillisLimit) {
            fail(format("Writing took too long. Expected %d millis but was %d millis.",
                        writeMillisLimit,
                        writeTime));
        }

        logger().atDebug()
                .log(() -> format("Writing took %d millis.", writeTime));

        try {
            Thread.sleep(1000);
        } catch (InterruptedException e) {
            fail(Throwables.getStackTraceAsString(e));
        }

        var readStart = System.currentTimeMillis();

        // Do not test data equality here, only the sizes and time
        var readResults = storage.readAll();

        var readEnd = System.currentTimeMillis();
        var readTime = readEnd - readStart;

        if (readTime > readMillisLimit) {
            fail(format("Reading took too long. Expected %d millis but was %d millis.",
                        readMillisLimit,
                        readTime));
        }
        logger().atDebug()
                .log(() -> format("Reading took %d millis.", readTime));

        assertEquals(records.size(), size(readResults), "Unexpected record count read.");
    }

    /**
     * A supplier of the records to write into the Datastore for the check.
     *
     * <p>It's recommended to provide generic non-empty records to make the check closer to a
     * real-life cases.
     *
     * @param <I>
     *         the type of the record ID
     * @param <R>
     *         the type of the record
     */
    public interface EntryFactory<I, R extends Message> {

        /**
         * Creates a new identifier.
         */
        I newId();

        /**
         * Creates a record for the passed identifier.
         */
        R newRecord(I id);
    }

    /**
     * A builder for the {@code BigDataTester}.
     *
     * @param <I>
     *         the target type of the ID in the tested {@link RecordStorage}
     * @param <R>
     *         the type of the record served by the {@code RecordStorage} under test
     */
    public static class Builder<I, R extends Message> {

        private int bulkSize;
        private EntryFactory<I, R> entryFactory;
        private long writeMillisLimit;
        private long readMillisLimit;

        /**
         * Prevents direct instantiation.
         */
        private Builder() {
        }

        /**
         * Assigns the site of the test bulk.
         *
         * @param bulkSize
         *         the size of the test bulk; the {@link EntryFactory} methods will be
         *         called exactly this number of times; the default value is
         *         {@link #DEFAULT_BULK_SIZE}
         */
        @SuppressWarnings("unused")
        public Builder<I, R> setBulkSize(int bulkSize) {
            checkArgument(bulkSize > 0,
                          "The records bulk size should be greater then 0.");
            this.bulkSize = bulkSize;
            return this;
        }

        /**
         * Assigns an {@link EntryFactory} which generates the test data.
         */
        public Builder<I, R> setEntryFactory(EntryFactory<I, R> entryFactory) {
            this.entryFactory = entryFactory;
            return this;
        }

        /**
         * Assigns the the max time in milliseconds which is allowed for the write
         * operation to execute for.
         */
        public Builder<I, R> setWriteLimit(long writeMillisLimit) {
            checkArgument(writeMillisLimit > 0,
                          "The write time limit should be greater then 0.");
            this.writeMillisLimit = writeMillisLimit;
            return this;
        }

        /**
         * Assigns the max time in milliseconds which is allowed for the read
         * operation to execute for.
         */
        public Builder<I, R> setReadLimit(long readMillisLimit) {
            checkArgument(readMillisLimit > 0,
                          "The read time limit should be greater then 0.");
            this.readMillisLimit = readMillisLimit;
            return this;
        }

        /**
         * Creates new instance of the {@code BigDataTester}.
         */
        public BigDataTester<I, R> build() {
            checkNotNull(entryFactory);
            if (bulkSize == 0) {
                bulkSize = DEFAULT_BULK_SIZE;
            }
            checkArgument(writeMillisLimit != 0, "Write time limit should be set.");
            checkArgument(readMillisLimit != 0, "Read time limit should be set.");
            var tester = new BigDataTester<>(this);
            return tester;
        }
    }
}
