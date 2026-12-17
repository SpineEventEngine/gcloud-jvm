---
slug: instance-based-environment
branch: claude/bump-pagefile-action-306680
owner: claude
status: in-review
started: 2026-12-16
---

## Goal

Migrate to the latest `config` and local Spine dependencies, and adapt the code to the recent
API changes of `base-libraries` and `core-jvm`.

## Context

- `core-jvm` (`.577` -> `.1060`): `ServerEnvironment` and `Application` are instances created
  by builders; the tenant index belongs to the `Application`; gRPC services refuse the requests
  of the tenants missing in the index.
- `base-libraries` (`.462` -> `.476`): `TypeUrl` is deprecated in favor of `TypeName`.
- The index keeps tenants in Datastore: `NamespaceIndex.keep()` stores a `Tenant` record
  in the namespace of the tenant. A namespace exists only while it has entities. Core's
  `DefaultTenantStorage` was not used, because it does not know the tenants that already
  have data.

## Plan

- [x] Pull `config`; update local dependencies.
- [x] `DatastoreStorageFactory.configureTenantIndex(Application.Builder)`.
- [x] `NamespaceIndex`: override `contains(TenantId)`, make `keep()` durable.
- [x] Replace `TypeUrl` with `TypeName`; deprecate the overloads accepting `TypeUrl`.
- [x] Adapt tests to the fixtures of `core-jvm`; add `NamespaceIndexSpec` and `DsCatchUpStorageSpec`.
- [x] Update `README.md` and `docs/opentelemetry.md`.
- [x] Bump the version to `2.0.0-SNAPSHOT.250` (breaking API change).
- [x] Full build with the emulator tests.
