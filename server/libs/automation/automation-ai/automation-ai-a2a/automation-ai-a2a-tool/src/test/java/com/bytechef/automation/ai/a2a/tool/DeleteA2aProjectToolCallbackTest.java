/*
 * Copyright 2025 ByteChef
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.bytechef.automation.ai.a2a.tool;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.bytechef.commons.util.JsonUtils;
import com.bytechef.test.extension.ObjectMapperSetupExtension;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import tools.jackson.databind.JsonNode;

/**
 * @author Ivica Cardic
 */
@ExtendWith(ObjectMapperSetupExtension.class)
class DeleteA2aProjectToolCallbackTest {

    private final A2aServerToolFixture fixture = new A2aServerToolFixture();

    private final DeleteA2aProjectToolCallback deleteA2aProjectToolCallback =
        new DeleteA2aProjectToolCallback(fixture.a2aProjectFacade, fixture.a2aServerToolSupport);

    @Test
    void testDetachesTheProjectFromTheServer() {
        fixture.givenWorkspaceA2aServer(11L);
        fixture.givenA2aProject(11L, 21L, 31L);

        JsonNode result = call("{\"a2aServerId\":11,\"a2aProjectId\":21}");

        assertThat(result.get("a2aProjectId")
            .asLong()).isEqualTo(21L);
        assertThat(result.get("deleted")
            .asBoolean()).isTrue();

        verify(fixture.a2aProjectFacade).deleteA2aProject(21L);
    }

    @Test
    void testRefusesAServerOutsideTheWorkspace() {
        fixture.givenWorkspaceA2aServer(11L);

        JsonNode result = call("{\"a2aServerId\":12,\"a2aProjectId\":21}");

        assertThat(result.get("error")
            .asString()).contains("A2A server 12 not found in this workspace");

        verify(fixture.a2aProjectFacade, never()).deleteA2aProject(anyLong());
    }

    @Test
    void testIsGatedByTheDeletePrefix() {
        assertThat(deleteA2aProjectToolCallback.getToolDefinition()
            .name()).startsWith("delete");
    }

    private JsonNode call(String toolInput) {
        return JsonUtils.readTree(
            deleteA2aProjectToolCallback.call(toolInput, A2aServerToolFixture.workspaceToolContext()));
    }
}
