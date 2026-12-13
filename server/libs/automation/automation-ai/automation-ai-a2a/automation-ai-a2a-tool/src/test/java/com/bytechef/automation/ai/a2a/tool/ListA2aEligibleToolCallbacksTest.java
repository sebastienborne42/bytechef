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
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.bytechef.automation.configuration.domain.Project;
import com.bytechef.automation.configuration.domain.ProjectVersion;
import com.bytechef.automation.configuration.domain.ProjectWorkflow;
import com.bytechef.automation.configuration.dto.ProjectDTO;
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
class ListA2aEligibleToolCallbacksTest {

    private final A2aServerToolFixture fixture = new A2aServerToolFixture();

    @Test
    void testListsOnlyProjectsWithAPublishedVersion() {
        ProjectDTO publishedProjectDTO = projectDTO(31L, "Tickets", ProjectVersion.Status.PUBLISHED);
        ProjectDTO draftProjectDTO = projectDTO(32L, "Drafts", ProjectVersion.Status.DRAFT);

        when(fixture.projectFacade.getWorkspaceProjects(
            null, null, false, null, null, null, A2aServerToolFixture.WORKSPACE_ID))
                .thenReturn(List.of(publishedProjectDTO, draftProjectDTO));

        ListA2aEligibleProjectsToolCallback listA2aEligibleProjectsToolCallback =
            new ListA2aEligibleProjectsToolCallback(fixture.a2aServerToolSupport);

        JsonNode result = JsonUtils.readTree(
            listA2aEligibleProjectsToolCallback.call("{}", A2aServerToolFixture.workspaceToolContext()));

        assertThat(result.size()).isEqualTo(1);

        JsonNode project = result.get(0);

        assertThat(project.get("projectId")
            .asLong()).isEqualTo(31L);
        assertThat(project.get("publishedVersions")
            .get(0)
            .asInt()).isEqualTo(1);
    }

    @Test
    void testListsTheEligibleWorkflowsWithTheirLabels() {
        fixture.givenProject(31L, A2aServerToolFixture.WORKSPACE_ID);
        fixture.givenWorkflow("workflow-1", "Triage");

        ProjectWorkflow projectWorkflow = mock(ProjectWorkflow.class);

        when(projectWorkflow.getWorkflowId()).thenReturn("workflow-1");
        when(fixture.a2aProjectFacade.getA2aEligibleProjectVersionWorkflows(31L, 3))
            .thenReturn(List.of(projectWorkflow));

        JsonNode result = callListA2aEligibleWorkflows("{\"projectId\":31,\"projectVersion\":3}");

        JsonNode workflow = result.get(0);

        assertThat(workflow.get("workflowId")
            .asString()).isEqualTo("workflow-1");
        assertThat(workflow.get("label")
            .asString()).isEqualTo("Triage");
    }

    @Test
    void testRefusesTheWorkflowsOfAProjectOfAnotherWorkspace() {
        fixture.givenProject(31L, 99L);

        JsonNode result = callListA2aEligibleWorkflows("{\"projectId\":31,\"projectVersion\":3}");

        assertThat(result.get("error")
            .asString()).contains("Project 31 not found in this workspace");

        verify(fixture.a2aProjectFacade, never()).getA2aEligibleProjectVersionWorkflows(anyLong(), anyInt());
    }

    private JsonNode callListA2aEligibleWorkflows(String toolInput) {
        ListA2aEligibleWorkflowsToolCallback listA2aEligibleWorkflowsToolCallback =
            new ListA2aEligibleWorkflowsToolCallback(fixture.a2aProjectFacade, fixture.a2aServerToolSupport);

        return JsonUtils.readTree(
            listA2aEligibleWorkflowsToolCallback.call(toolInput, A2aServerToolFixture.workspaceToolContext()));
    }

    private static ProjectDTO projectDTO(long projectId, String name, ProjectVersion.Status status) {
        ProjectVersion projectVersion = new ProjectVersion(1);

        projectVersion.setStatus(status);

        Project project = new Project();

        project.setId(projectId);
        project.setName(name);
        project.setProjectVersions(List.of(projectVersion));

        return new ProjectDTO(null, project, List.of(), List.of());
    }
}
