This folder contains sample configurations of Datastore indexes.

Depending on the mode in which your Datastore runs, choose either:

- `index-datastore-native.yaml` for the Datastore in native mode, or
- `index-firestore-in-datastore-mode.yaml` for the Firestore in Datastore mode.

Both files list the same indexes, because the framework runs the same queries in both modes.
They are the indexes for the system records, such as `Event` and `InboxMessage`, and the samples
for the records of your entities. The comments in the files tell which indexes are optional.
When changing one of the files, please update the other one too.

To use a sample:

1. Copy it to your project under the name `index.yaml`. The `gcloud` tool accepts no other name.
2. Replace the sample kinds with those of your Bounded Contexts and entities.
3. Remove the indexes your application does not need, and add those for your own queries.
4. Run `gcloud datastore indexes create <path to your index.yaml>`.

A query which has no matching index fails with the `FAILED_PRECONDITION` error. By default,
the Datastore emulator does not report missing indexes, so tests may pass without them.
