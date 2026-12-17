# Upgrading the inbox storage

*Applies when upgrading to `2.0.0-SNAPSHOT.260` or later from an earlier version.*

## What changed

The `received_at` property of the `spine.server.delivery.InboxMessage` kind tells when a message
was received. Previously, it was a date-time value. Now it is an integer: the number of nanoseconds
since the Unix epoch.

Date-time values in Datastore are precise only to the microsecond. The messages received within
the same microsecond had equal values, so their order was not preserved. Such messages could also
be skipped when reading the inbox page by page, because the next page starts with the messages
received strictly later than the last one read.

The new format is used even if the application sets its own column mapping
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

This section describes how date-time and integer values work together. It is based on the checks
made with the Datastore emulator, with and without its Firestore in Datastore mode.

Datastore sorts all date-time values before the new integer ones. Therefore, the new version reads
the old messages first, and still delivers them.

However, if a shard has more than one page of old messages, some new messages may be delivered
before the rest of the old ones. To get the next page, the new version asks for the messages with
`received_at` greater than an integer. No date-time value matches this condition, so the remaining
old messages are skipped until the shard is read from the start again.

> [!WARNING]
> Do not run the old and the new versions side by side, e.g. during a rolling update. The old
> version asks for the messages with `received_at` greater than a date-time value. All integer
> values match this condition, no matter when the messages were received. Therefore, the old version
> may read the same new messages repeatedly, taking them for the next page.

## Rolling back

The messages stored by the new version keep their integer values after a rollback to an earlier
version. The earlier version would read them as described in the warning above. To avoid this, let
the pending messages be delivered before rolling back, following the same steps as for upgrading.
