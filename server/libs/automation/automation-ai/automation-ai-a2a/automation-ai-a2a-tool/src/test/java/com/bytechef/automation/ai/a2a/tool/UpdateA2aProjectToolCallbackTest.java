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
class UpdateA2aProjectToolCallbackTest {

    private final A2aServerToolFixture fixture = new A2aServerToolFixture();

    private final UpdateA2aProjectToolCallback updateA2aProjectToolCallback =
        new UpdateA2aProjectToolCallback(fixture.a2aProjectFacade, fixture.a2aServerToolSupport);

    @Test
    void testReplacesTheExposedWorkflows() {
        fixture.givenWorkspaceA2aServer(11L);

        A2aProject a2aProject = fixture.givenA2aProject(11L, 21L, 31L);

        fixture.givenA2aProjectWorkflow(21L, 41L);

        when(fixture.a2aProjectFacade.updateA2aProject(21L, List.of("workflow-1", "workflow-2")))
            .thenReturn(a2aProject);

        JsonNode result = call(
            "{\"a2aServerId\":11,\"a2aProjectId\":21,\"workflowIds\":[\"workflow-1\",\"workflow-2\"]}");

        assertThat(result.get("a2aProjectId")
            .asLong()).isEqualTo(21L);

        verify(fixture.a2aProjectFacade).updateA2aProject(21L, List.of("workflow-1", "workflow-2"));
    }

    @Test
    void testRefusesAProjectOfAnotherServer() {
        fixture.givenWorkspaceA2aServer(11L);
        fixture.givenA2aProject(11L, 21L, 31L);

        JsonNode result = call("{\"a2aServerId\":11,\"a2aProjectId\":22,\"workflowIds\":[\"workflow-1\"]}");

        assertThat(result.get("error")
            .asString()).contains("A2A project 22 is not attached to A2A server 11");

        verify(fixture.a2aProjectFacade, never()).updateA2aProject(anyLong(), anyList());
    }

    @Test
    void testPointsAnEmptyWorkflowListToDeleteA2aProject() {
        JsonNode result = call("{\"a2aServerId\":11,\"a2aProjectId\":21,\"workflowIds\":[]}");

        assertThat(result.get("error")
            .asString()).contains("deleteA2aProject");
    }

    private JsonNode call(String toolInput) {
        return JsonUtils.readTree(
            updateA2aProjectToolCallback.call(toolInput, A2aServerToolFixture.workspaceToolContext()));
    }
}
