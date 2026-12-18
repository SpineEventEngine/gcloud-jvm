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

package io.spine.server.storage.datastore.given;

import io.spine.server.delivery.ShardIndex;

import static com.google.common.base.Preconditions.checkArgument;

/**
 * A utility for working with {@link io.spine.server.delivery.ShardIndex ShardIndex} instances
 * in Datastore-related tests.
 */
public final class TestShardIndex {

    /**
     * Prevents this utility from instantiating.
     */
    private TestShardIndex() {
    }

    /**
     * Creates a new {@link ShardIndex}.
     */
    public static ShardIndex newIndex(int shardIndex, int totalShards) {
        checkArgument(shardIndex > 0,
                      "Shard index must be positive");
        checkArgument(shardIndex < totalShards,
                      "Shard index must be less than the total number of shards");
        return ShardIndex.newBuilder()
                .setIndex(shardIndex)
                .setOfTotal(totalShards)
                .build();
    }
}
