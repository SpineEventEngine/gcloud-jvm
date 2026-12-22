---
slug: framework-timestamp-nanos
branch: timestamp-columns-int64
owner: claude
status: in-progress
started: 2026-12-21
---

## Goal

Store the `Timestamp` columns of the framework's own records in Datastore as nanoseconds
since the epoch, in `LongValue`s, whatever column mapping the application sets. Keep the native
Datastore date-time type as the default for the application's own columns.

## Context

- Since Base `5973d35`, `Time.currentTime()` fills the last three digits of nanoseconds.
  Datastore date-time values keep only microseconds. The framework reads the event store
  page by page by time, so it needs the full precision. `jdbc-storage` already stores
  `Timestamp`s as numbers of nanoseconds.
- Decided by the owner (2026-12-21, corrected after the PR opened):
  - The framework columns are locked to nanoseconds in `LongValue`s. An application cannot override
    them. Its own mapping applies only to its own records. The docs say so.
  - The application's `Timestamp` columns map to Datastore date-time values by default:
    domain values don't need nanoseconds, and apps must not be forced into an artificial
    mapping. `DsColumnMapping.ofTimestamp()` keeps `TimestampValue`.
  - The upper limit of year 2262 is fine for the framework columns.
  - No Spine 2.0 data exists, so no migration and no upgrade guide are needed.
  - #214's change comes in here: `ColumnPredicate` compares Datastore date-time values to
    the microsecond, so a read by IDs matches what a Datastore query matches. #214 and
    core-jvm#1829 are closed unmerged.
- The framework records: `InboxMessage`, `Event` (the event store and the entities' event history),
  `CatchUp`, the entities' state history (`EntityStateKey` identifiers), and the shard sessions.
  The state history has the entity state class as its source type, like the entity storage
  itself, so it is told apart by its identifier type.

## Plan

- [x] `FrameworkRecords`: which specs are framework ones, and their column mapping
      (`DsColumnMapping` with `Timestamp` → `LongValue` of `Timestamps.toNanos`).
- [x] `DatastoreStorageFactory.mappingFor()` and `DsSessionStorage` use it; remove
      `InboxColumnMapping`.
- [x] Keep `DsColumnMapping.ofTimestamp()` → `TimestampValue`; bring #214's `ColumnPredicate`
      rounding and its tests.
- [x] Tests: `FrameworkRecordsSpec`; an emulator test that a custom mapping does not reach
      the framework records, that the default mapping stores app `Timestamp`s as date-time
      values, and that the event store keeps the order within a microsecond.
- [x] Docs: README, `setColumnMapping()` Javadoc, `DsColumnMapping.ofTimestamp()` Javadoc.
      Delete `docs/inbox-storage-upgrade.md` and `.agents/tasks/inbox-received-at-int64.md`.
- [ ] `./gradlew build dokkaGenerate`; pre-PR; update the PR description; mark ready after
      green CI.
- [x] Use core-jvm's `io.spine.server.storage.FrameworkRecords` (core-jvm#1830,
      `2.0.0-SNAPSHOT.1082`) instead of the local list; keep only the mapping here, as
      `config/FrameworkColumnMapping`. CI passes only after core-jvm#1830 is published.
- [x] Bump core-jvm to `2.0.0-SNAPSHOT.1083`, the first version with `FrameworkRecords` whose
      artifacts are attested: `.1082` was published only in part, and never attested.
