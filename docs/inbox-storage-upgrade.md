# Upgrading the inbox storage

*Applies when upgrading to `2.0.0-SNAPSHOT.260` or later from an earlier version.*

## What changed

The `received_at` property of the `spine.server.delivery.InboxMessage` kind tells when a message
was received. Previously, it was a date-time value. Now it is an integer: the number of nanoseconds
since the Unix epoch.

Date-time values in Datastore are precise only to the microsecond. The messages received within
the same microsecond had equal values, so their order was not preserved. Such messages could also
be skipped when reading the inbox page by page.

This applies even if the application sets its own column mapping
via `DatastoreStorageFactory.Builder.setColumnMapping()`. All other records, such as events and
entity states, store `Timestamp`s as before.

The indexes need no changes, because they do not depend on the type of the property.

## How to upgrade

The library does **not** convert the messages that are already stored. Please upgrade this way:

1. Stop sending new commands and events to the application.
2. Wait until the pending messages are delivered.
3. Stop all nodes running the old version.
4. Start the nodes running the new version.

## If some old messages remain

The new version still delivers them. Datastore sorts the old values before the new ones, so
the old messages are read first. However, if a shard has more than one page of old messages,
the new messages may be delivered before the rest of the old ones.

> [!WARNING]
> Do not run the old and the new versions side by side, e.g. during a rolling update. For the old
> version, all messages with integer values are newer than any date-time value. It may read
> the same messages again and again, as if they were the next page.

The same applies to rolling back to an earlier version: let the pending messages be delivered first.
