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

package io.spine.server.storage.datastore;

import com.google.cloud.datastore.Datastore;

import java.io.Serial;

import static com.google.common.base.Preconditions.checkNotNull;

/**
 * A value-type representing the Google Cloud project ID.
 */
public final class ProjectId extends DsIdentifier {

    @Serial
    private static final long serialVersionUID = 0L;

    private ProjectId(String value) {
        super(value);
    }

    /**
     * Creates a new instance of {@code ProjectId} with the passed value.
     *
     * @param projectId
     *         the actual project ID value
     * @return new instance of {@code ProjectId}
     */
    public static ProjectId of(String projectId) {
        var result = new ProjectId(checkNotNull(projectId));
        return result;
    }

    /**
     * Creates new instance of {@code ProjectId} with the value taken from the passed
     * {@linkplain Datastore Datastore config}.
     *
     * @param datastore
     *         the {@link Datastore} instance to take the value from
     * @return new instance of {@code ProjectId}
     */
    public static ProjectId of(Datastore datastore) {
        checkNotNull(datastore);
        var options = datastore.getOptions();
        var value = options.getProjectId();
        return of(value);
    }
}
