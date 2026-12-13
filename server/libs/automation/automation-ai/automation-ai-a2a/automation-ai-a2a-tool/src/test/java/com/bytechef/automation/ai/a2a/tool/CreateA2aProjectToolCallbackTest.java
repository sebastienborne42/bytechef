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
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.bytechef.automation.ai.a2a.domain.A2aProject;
import com.bytechef.commons.util.JsonUtils;
import com.bytechef.test.extension.ObjectMapperSetupExtension;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import tools.jackson.databind.JsonNode;

/**
 * @author Ivica Cardic
 */
@ExtendWith(ObjectMapperSetupExtension.class)
class CreateA2aProjectToolCallbackTest {

    private final A2aServerToolFixture fixture = new A2aServerToolFixture();

    private final CreateA2aProjectToolCallback createA2aProjectToolCallback =
        new CreateA2aProjectToolCallback(fixture.a2aProjectFacade, fixture.a2aServerToolSupport);

    @Test
    void testAttachesTheProjectVersionWithTheSelectedWorkflows() {
        fixture.givenWorkspaceA2aServer(11L);

        A2aProject a2aProject = fixture.givenA2aProject(11L, 21L, 31L);

        fixture.givenA2aProjectWorkflow(21L, 41L);

        when(fixture.a2aProjectFacade.createA2aProject(11L, 31L, 3, List.of("workflow-1")))
            .thenReturn(a2aProject);

        JsonNode result = call(
            "{\"a2aServerId\":11,\"projectId\":31,\"projectVersion\":3,\"workflowIds\":[\"workflow-1\"]}");

        assertThat(result.get("a2aProjectId")
            .asLong()).isEqualTo(21L);
        assertThat(result.get("skills")
            .get(0)
            .get("workflowId")
            .asString()).isEqualTo("workflow-1");

        verify(fixture.a2aProjectFacade).createA2aProject(11L, 31L, 3, List.of("workflow-1"));
    }

    @Test
    void testRefusesAProjectOfAnotherWorkspace() {
        fixture.givenWorkspaceA2aServer(11L);
        fixture.givenProject(31L, 99L);

        JsonNode result = call(
            "{\"a2aServerId\":11,\"projectId\":31,\"projectVersion\":3,\"workflowIds\":[\"workflow-1\"]}");

        assertThat(result.get("error")
            .asString()).contains("Project 31 not found in this workspace");

        verify(fixture.a2aProjectFacade, never()).createA2aProject(anyLong(), anyLong(), anyInt(), anyList());
    }

    @Test
    void testRequiresAtLeastOneWorkflow() {
        JsonNode result = call("{\"a2aServerId\":11,\"projectId\":31,\"projectVersion\":3,\"workflowIds\":[]}");

        assertThat(result.get("error")
            .asString()).isEqualTo("workflowIds must list at least one workflow");
    }

    @Test
    void testSurfacesTheFacadeValidationMessage() {
        fixture.givenWorkspaceA2aServer(11L);
        fixture.givenProject(31L, A2aServerToolFixture.WORKSPACE_ID);

        when(fixture.a2aProjectFacade.createA2aProject(11L, 31L, 2, List.of("workflow-1")))
            .thenThrow(new IllegalArgumentException("Version 2 of project 31 is not published"));

        JsonNode result = call(
            "{\"a2aServerId\":11,\"projectId\":31,\"projectVersion\":2,\"workflowIds\":[\"workflow-1\"]}");

        assertThat(result.get("error")
            .asString()).isEqualTo("Version 2 of project 31 is not published");
    }

    private JsonNode call(String toolInput) {
        return JsonUtils.readTree(
            createA2aProjectToolCallback.call(toolInput, A2aServerToolFixture.workspaceToolContext()));
    }
}
