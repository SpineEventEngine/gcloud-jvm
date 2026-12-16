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

package io.spine.server.storage.datastore.tenant

import com.google.cloud.datastore.Datastore
import com.google.cloud.datastore.Entity
import com.google.cloud.datastore.Key
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.collections.shouldNotContain
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.spine.base.Identifier.newUuid
import io.spine.core.TenantId
import io.spine.core.tenantId
import io.spine.server.storage.datastore.Kind
import io.spine.server.tenant.Tenant
import io.spine.server.tenant.TenantIndex
import io.spine.testing.server.storage.datastore.EmulatorTest
import io.spine.testing.server.storage.datastore.TestDatastores
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

/**
 * Tests how [NamespaceIndex] registers tenants, and tells if a tenant is registered.
 *
 * Supplements the Java-based [NamespaceIndexTest].
 *
 * Two indexes built on top of one Datastore instance stand for two server nodes,
 * or for one node before and after a restart.
 */
@DisplayName("`NamespaceIndex`, when telling if a tenant is registered, should")
@EmulatorTest
internal class NamespaceIndexSpec {

    private val datastore: Datastore = TestDatastores.local()
    private val index = newIndex()

    @Test
    fun `not have a tenant which was not registered and has no data`() {
        val tenant = newTenant()

        index.contains(tenant) shouldBe false
        index.all() shouldNotContain tenant
    }

    @Test
    fun `have a tenant registered via another index`() {
        val tenant = newTenant()
        newIndex().keep(tenant)

        index.contains(tenant) shouldBe true
        index.all() shouldContain tenant
    }

    @Test
    fun `not remember a negative answer`() {
        val tenant = newTenant()
        index.contains(tenant) shouldBe false

        newIndex().keep(tenant)

        index.contains(tenant) shouldBe true
    }

    @Test
    fun `have a tenant with data, even if the tenant was not registered`() {
        val tenant = newTenant()
        datastore.put(dataOf(tenant))

        index.contains(tenant) shouldBe true
    }

    @Test
    fun `keep a registered tenant after its data is deleted`() {
        val tenant = newTenant()
        val data = dataOf(tenant)
        datastore.put(data)
        // Makes the index learn the namespace from the data.
        index.contains(tenant) shouldBe true
        index.keep(tenant)

        datastore.delete(data.key)

        newIndex().contains(tenant) shouldBe true
    }

    @Test
    fun `not overwrite the record of a registered tenant`() {
        val tenant = newTenant()
        index.keep(tenant)
        val stored = datastore.get(recordKeyOf(tenant)).shouldNotBeNull()

        newIndex().keep(tenant)

        datastore.get(recordKeyOf(tenant)) shouldBe stored
    }

    @Test
    fun `let only one of the nodes registering a tenant at once store the record`() {
        val tenant = newTenant()
        val nodes = 8
        val start = CountDownLatch(1)
        val executor = Executors.newFixedThreadPool(nodes)
        try {
            val stored = (1..nodes).map {
                executor.submit<Entity> {
                    val node = newIndex()
                    start.await()
                    node.keep(tenant)
                    datastore.get(recordKeyOf(tenant)).shouldNotBeNull()
                }
            }
            start.countDown()

            stored.map { it.get(30, TimeUnit.SECONDS) }.toSet() shouldHaveSize 1
        } finally {
            executor.shutdownNow()
        }
    }

    @Test
    fun `answer about a known tenant while a query to Datastore is running`() {
        val queryStarted = CountDownLatch(1)
        val finishQuery = CountDownLatch(1)
        val slowQuery = NamespaceIndex.NamespaceQuery {
            queryStarted.countDown()
            finishQuery.await()
            emptyList<Key>().iterator()
        }
        val slowIndex = NamespaceIndex(
            slowQuery, { _, _ -> }, true, NamespaceConverterFactory.defaults()
        )
        val known = newTenant()
        slowIndex.keep(known)

        val executor = Executors.newFixedThreadPool(2)
        try {
            val unknown = executor.submit<Boolean> { slowIndex.contains(newTenant()) }
            queryStarted.await(10, TimeUnit.SECONDS) shouldBe true

            executor.submit<Boolean> { slowIndex.contains(known) }
                .get(10, TimeUnit.SECONDS) shouldBe true

            finishQuery.countDown()
            unknown.get(10, TimeUnit.SECONDS) shouldBe false
        } finally {
            finishQuery.countDown()
            executor.shutdownNow()
        }
    }

    @Test
    fun `register a tenant under the custom namespace of the storage factory`() {
        val prefix = "Vprefix"
        val converters =
            PrefixedNamespaceConverterFactory(prefix, NamespaceConverterFactory.defaults())
        val tenant = newTenant()
        newIndex(converters).keep(tenant)

        newIndex(converters).contains(tenant) shouldBe true
        datastore.get(recordKeyOf(tenant, "$prefix.V${tenant.value}")).shouldNotBeNull()
    }

    private fun newIndex(
        converters: NamespaceConverterFactory = NamespaceConverterFactory.defaults()
    ): TenantIndex = DatastoreTenants.index(datastore, converters)

    private fun newTenant(): TenantId = tenantId { value = newUuid() }

    private fun recordKeyOf(tenant: TenantId, namespace: String = "V${tenant.value}"): Key =
        datastore.newKeyFactory()
            .setNamespace(namespace)
            .setKind(Kind.of(Tenant::class.java).value())
            .newKey("tenant")

    private fun dataOf(tenant: TenantId): Entity {
        val key = datastore.newKeyFactory()
            .setNamespace("V${tenant.value}")
            .setKind("data")
            .newKey("some-data")
        return Entity.newBuilder(key).build()
    }
}
