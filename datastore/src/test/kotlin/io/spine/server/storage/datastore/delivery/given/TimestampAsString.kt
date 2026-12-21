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

package io.spine.server.storage.datastore.delivery.given

import com.google.cloud.datastore.StringValue
import com.google.cloud.datastore.Value
import com.google.common.collect.ImmutableMap
import com.google.protobuf.Timestamp
import com.google.protobuf.util.Timestamps
import io.spine.server.storage.ColumnTypeMapping
import io.spine.server.storage.datastore.config.DsColumnMapping

/**
 * A column mapping which stores [Timestamp]s as strings, overriding the default rule
 * of [DsColumnMapping].
 *
 * Stands for the mapping customized by an application. The type of the stored value tells
 * whether this rule was applied: neither the default rule nor the mapping of the framework
 * records produces strings.
 */
internal class TimestampAsString : DsColumnMapping() {

    override fun customMapping(): ImmutableMap<Class<*>, ColumnTypeMapping<*, out Value<*>>> {
        val asString = ColumnTypeMapping<Timestamp, StringValue> {
            StringValue.of(Timestamps.toString(it))
        }
        return ImmutableMap.of(Timestamp::class.java, asString)
    }
}
