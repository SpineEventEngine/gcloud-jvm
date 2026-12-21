---
slug: timestamp-columns-int64
branch: timestamp-columns-int64
owner: claude
status: in-progress
started: 2026-12-21
---

## Goal

Store `Timestamp` columns in Datastore as `int64` nanoseconds since the epoch, and keep
the columns of the framework's own records in this format whatever column mapping
the application sets.

## Context

- Since Base `5973d35`, `Time.currentTime()` fills the last three digits of nanoseconds.
  Datastore date-time values keep only microseconds. The framework reads the event store
  page by page by time, so it needs the full precision. `jdbc-storage` already stores
  `Timestamp`s as `int64` nanoseconds.
- Decided by the owner (2026-12-21):
  - The default rule of `DsColumnMapping` for `Timestamp` becomes `int64` nanoseconds.
  - The upper limit of year 2262 is fine.
  - The columns of the framework records always use the mapping of this library. An application
    cannot override them. Its own mapping applies only to its own records. The docs say so.
  - No Spine 2.0 data exists, so no migration and no upgrade guide are needed.
  - This replaces #214, which rounded comparisons to the microsecond. Both #214 and core-jvm#1829
    are closed unmerged.
- The framework records: `InboxMessage`, `Event` (the event store and the entities' event history),
  `CatchUp`, the entities' state history (`EntityStateKey` identifiers), and the shard sessions.
  The state history has the entity state class as its source type, like the entity storage
  itself, so it is told apart by its identifier type.

## Plan

- [x] `DsColumnMapping.ofTimestamp()` → `LongValue` of `Timestamps.toNanos`.
- [x] `FrameworkRecords`: which specs are framework ones, and their column mapping.
- [x] `DatastoreStorageFactory.mappingFor()` and `DsSessionStorage` use it; remove
      `InboxColumnMapping`.
- [x] Tests: update `TimestampValue` expectations; `FrameworkRecordsSpec`; an emulator test that
      a custom mapping does not reach the framework records and that the event store keeps
      the order within a microsecond.
- [x] Docs: README, `setColumnMapping()` Javadoc. Delete `docs/inbox-storage-upgrade.md` and
      `.agents/tasks/inbox-received-at-int64.md`.
- [ ] Bump the version; `./gradlew build dokkaGenerate`; pre-PR; draft PR.
