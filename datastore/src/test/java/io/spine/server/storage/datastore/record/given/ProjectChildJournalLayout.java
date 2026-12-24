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

package io.spine.server.storage.datastore.record.given;

import io.spine.core.Event;
import io.spine.core.EventId;
import io.spine.query.RecordQuery;
import io.spine.server.storage.datastore.Kind;
import io.spine.server.storage.datastore.config.EntityGroupLayout;
import io.spine.server.storage.datastore.record.RecordId;
import io.spine.test.storage.StgProject;

/**
 * An ancestor-child layout for the event journal of the {@link StgProject} entities,
 * exercising the {@code Kind}-accepting constructor of {@link EntityGroupLayout}:
 * the journaled events are stored as children of a project record.
 *
 * <p>The ancestor is fixed to {@link #PARENT_RECORD_ID} — enough for the tests
 * observing the produced keys.
 */
public final class ProjectChildJournalLayout
        extends EntityGroupLayout<EventId, Event, StgProject> {

    public static final String KIND = "grouped_project_journal";
    public static final String PARENT_RECORD_ID = "the-parent-project";

    public ProjectChildJournalLayout() {
        super(Kind.of(KIND), StgProject.class);
    }

    @Override
    protected RecordId asRecordId(EventId id) {
        return RecordId.ofEntityId(id);
    }

    @Override
    protected RecordId toAncestorRecordId(EventId id) {
        return RecordId.of(PARENT_RECORD_ID);
    }

    @Override
    protected RecordId extractAncestorId(RecordQuery<EventId, Event> query) {
        return RecordId.of(PARENT_RECORD_ID);
    }
}
