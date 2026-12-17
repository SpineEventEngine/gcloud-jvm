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

package io.spine.server.storage.datastore.given;

import io.spine.server.ContextSpec;

import static io.spine.server.ContextSpec.multiTenant;
import static io.spine.server.ContextSpec.singleTenant;
import static java.lang.System.getenv;

/**
 * A utility class for analyzing the test environment at runtime.
 */
public final class TestEnvironment {

    private static final String TRUE = "true";

    /** Prevents the utility class instantiation. */
    private TestEnvironment() {
    }

    /**
     * Shows if the current test JVM is started within a continuous integration service.
     *
     * <p>This method relies on the convention for the CI services to set the {@code CI}
     * environmental variable to {@code "true"}.
     *
     * @return {@code true} if the tests are run on a CI service, {@code false} otherwise
     * @see System#getenv()
     */
    @SuppressWarnings("CallToSystemGetenv")
    public static boolean runsOnCi() {
        var ciEnvValue = getenv("CI");
        var onCi = TRUE.equalsIgnoreCase(ciEnvValue);
        return onCi;
    }

    /**
     * Returns a new specification of a multi-tenant {@code BoundedContext} named after
     * this type.
     */
    public static ContextSpec multiTenantSpec() {
        return multiTenant(TestEnvironment.class.getSimpleName());
    }

    /**
     * Returns a new specification of a single-tenant {@code BoundedContext} named after
     * this type.
     */
    public static ContextSpec singleTenantSpec() {
        return singleTenant(TestEnvironment.class.getSimpleName());
    }
}
