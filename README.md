# gcloud-jvm

[![codecov][codecov-badge]][codecov]
[![Ubuntu build][ubuntu-build-badge]][gh-actions] &nbsp;
[![license][license-badge]][license]


[codecov]: https://codecov.io/gh/SpineEventEngine/gcloud-jvm
[codecov-badge]: https://codecov.io/gh/SpineEventEngine/gcloud-jvm/branch/master/graph/badge.svg
[gh-actions]: https://github.com/SpineEventEngine/gcloud-jvm/actions
[ubuntu-build-badge]: https://github.com/SpineEventEngine/gcloud-jvm/actions/workflows/build-on-ubuntu-gcloud.yml/badge.svg
[license]: http://www.apache.org/licenses/LICENSE-2.0
[license-badge]: https://img.shields.io/badge/license-Apache%20License%202.0-blue.svg?style=flat

 
Support for Spine-based Java apps running at Google Cloud.

### Java Version

Starting version `2.0.0-SNAPSHOT.180`, the artifacts of this library are being built with a Java 17
compilation target. Therefore, consumer applications have to use Java 17 or higher.

Versions starting from `2.0.0-SNAPSHOT.63` were built with Java 11, and earlier versions with Java 8.

### Artifacts

Gradle:

```kotlin
dependencies {
    // Datastore Storage support library.
    implementation("io.spine.gcloud:spine-datastore:$version")

    // Pub/Sub messaging support library.
    implementation("io.spine.gcloud:spine-pubsub:$version")

    // Datastore-related test utilities (if needed).
    testImplementation("io.spine.tools:gcloud-testlib:$version")
}
```

These artifacts should be used as a part of the Spine server application.
 
For the details on setting up the server environment please refer to
[Spine `core` modules][core-jvm] documentation. 

[core-jvm]: https://github.com/SpineEventEngine/core-jvm/

### Tracing

Distributed tracing is provided through OpenTelemetry. See
[Enabling OpenTelemetry tracing on Google Cloud](docs/opentelemetry.md) for setup.

### Migrating the event log

The event store of each Bounded Context lands in its own Datastore kind, such as
`Billing-Event`. Applications upgrading from the versions that kept a single
`spine.core.Event` kind shared by all contexts should migrate the stored events;
see [Migrating the event log](docs/event-log-migration.md).

### Storing time

By default, the columns of the `Timestamp` type are stored as Datastore date-time values.
These keep the time to the microsecond, which is enough for the values of a domain.

The records that the framework stores for its own needs are different: the events, the inbox
messages, the catch-up processes, the state history of entities, and the sessions of
the delivery shards. Their `Timestamp` columns are stored as the number of nanoseconds since
the Unix epoch, in Datastore `LongValue`s. The framework needs the full precision of
a `Timestamp`. For example, it reads the events page by page by the time of their creation.
A `LongValue` of nanoseconds holds the time from 1677-09-21 to 2262-04-11.

#### The column mapping of the framework records cannot be customized

An application may set its own column mapping via
`DatastoreStorageFactory.Builder.setColumnMapping()`. The mapping applies only to the records of
the application. It does not apply to the records of the framework listed above, which always
use their own mapping.

### Configuring Datastore

#### Datastore indexes

To run the application built on top of `gcloud-jvm`, Datastore instance requires some 
preliminary configuration. In particular, the indexes for the Spine internal record types should 
be set. The event store of each Bounded Context needs its own index. The entity types which read
their recent events or record their state history need their own indexes too.

Please see the [`datastore/config`](datastore/config/README.md) folder for the sample
configuration files. The comments in these files tell when each of the indexes is needed.

Please see the [Google Cloud Platform documentation][datastore-index] for the details.

[datastore-index]: https://cloud.google.com/datastore/docs/tools/indexconfig

##### Custom indexes

It is possible to store some of the Spine `Entity` fields in separate Datastore kind fields. 
Such an approach is useful to optimize read-side querying. In this case, more Datastore
indexes may be needed.

__Example:__
Assume you have a Projection type called `CustomerProjection`. Its state is declared in
the Protobuf type `my.company.Customer`, which has the columns `country` and `company_size`.
A query for the customers of one country sorted by the company size fails with
the `FAILED_PRECONDITION` error, unless there is an index for it:

```yaml
indexes:
  - kind: my.company.Customer
    properties:
      - name: archived
      - name: deleted
      - name: country
      - name: company_size
```

The index starts with `archived` and `deleted`, because only active entities are queried
by default. A query which only compares columns for equality needs no such index.

### Multi-tenant applications

An application serves only the requests of the tenants present in its tenant index. To keep
the index in the same Datastore instance, configure the builder of the `Application` using
the storage factory:

```java
var builder = Application.newBuilder()
        .setServerEnvironment(environment)
        .add(contextBuilder);
var application = storageFactory.configureTenantIndex(builder)
                                .build();
```

Register each new tenant when its onboarding is done, before it sends requests:

```java
application.tenantIndex().keep(tenantId);
```

The call stores a `spine.server.tenant.Tenant` record in the Datastore namespace of the tenant,
so the other nodes of the application see the tenant too. The tenants that already have data
in Datastore need no registration.

Datastore does not allow `@` in the names of namespaces, so it is replaced with `-at-`. Because of
this, the tenants `user@example.com` and `user-at-example.com` have the same namespace. Only one of
them can be registered: `keep()` fails for the other one, and its requests are refused. Please
register the existing tenants with such IDs. Until then, the requests of both are served, because
the data does not tell which of the two tenants it belongs to.

### Testing

This section describes testing the `gcloud-jvm` library itself.

#### Preconditions

The library utilizes Testcontainers in order 
to run a [local Datastore emulator](https://java.testcontainers.org/modules/gcloud/#datastore).

Therefore, a local Docker is required up and running to launch tests. 

#### Running the tests

To start a local Docker-based emulator and run test against it, run `./gradlew check`.

The emulator container is reused across tests and shuts down automatically after the test run
completes.

Some tests also verify a connection to a remote Datastore instance. In order to run those,
the corresponding credential file called `spine-dev.json` should be placed under
`<project root>/datastore/src/test/resources/` and `<project root>/testlib/src/test/resources/`.

Gradle build script is arranged to do that automatically upon running on CI.
