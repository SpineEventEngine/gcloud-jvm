---
slug: inbox-received-at-int64
branch: claude/bold-murdock-e5bcec
owner: claude
status: in-review
started: 2026-12-17
---

## Goal

Store the `Timestamp` column of `InboxMessage` (`received_at`) in Datastore as `int64`,
not as date-time.

## Context

- The unit is nanoseconds since the epoch. It is lossless, and `jdbc-storage` uses it too.
- Decided by the owner: messages stored earlier are covered by docs only, with no compatibility
  code or migration tool.
- Decided by the owner: the inbox uses `int64` even if the application sets its own
  column mapping.
- Checked on the emulator, in both modes: date-time values sort before the integers holding
  nanoseconds. With milliseconds, the order would be the opposite.
- `./config/pull` lowered `Base`, `Compiler`, `CoreJvm`, and `CoreJvmCompiler`; they were raised
  to the latest versions.

## Plan

- [x] Pull `config`; update local dependencies.
- [x] `InboxColumnMapping`, applied in `DatastoreStorageFactory`.
- [x] Tests: `InboxColumnMappingSpec`, `InboxMessageFormatIgTest`.
- [x] Docs: `docs/inbox-storage-upgrade.md`, `README.md`, the index samples.
- [x] Bump the version to `2.0.0-SNAPSHOT.260`.
- [x] `./gradlew build dokkaGenerate`.
