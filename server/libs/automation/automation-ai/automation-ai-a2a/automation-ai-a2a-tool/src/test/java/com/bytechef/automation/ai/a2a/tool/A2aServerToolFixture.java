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

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.bytechef.atlas.configuration.domain.Workflow;
import com.bytechef.atlas.configuration.service.WorkflowService;
import com.bytechef.automation.ai.a2a.domain.A2aProject;
import com.bytechef.automation.ai.a2a.domain.A2aProjectWorkflow;
import com.bytechef.automation.ai.a2a.domain.A2aServer;
import com.bytechef.automation.ai.a2a.facade.A2aProjectFacade;
import com.bytechef.automation.ai.a2a.facade.A2aProjectWorkflowFacade;
import com.bytechef.automation.ai.a2a.facade.A2aServerFacade;
import com.bytechef.automation.ai.tool.AutomationToolInvocationContext;
import com.bytechef.automation.configuration.domain.Project;
import com.bytechef.automation.configuration.domain.ProjectDeployment;
import com.bytechef.automation.configuration.domain.ProjectDeploymentWorkflow;
import com.bytechef.automation.configuration.facade.ProjectFacade;
import com.bytechef.automation.configuration.facade.WorkspaceFacade;
import com.bytechef.automation.configuration.service.ProjectDeploymentService;
import com.bytechef.automation.configuration.service.ProjectDeploymentWorkflowService;
import com.bytechef.automation.configuration.service.ProjectService;
import com.bytechef.platform.configuration.domain.Environment;
import java.util.List;
import java.util.Map;
import org.springframework.ai.chat.model.ToolContext;

/**
 * @author Ivica Cardic
 */
final class A2aServerToolFixture {

    static final long WORKSPACE_ID = 5L;

    final A2aProjectFacade a2aProjectFacade = mock(A2aProjectFacade.class);
    final A2aProjectWorkflowFacade a2aProjectWorkflowFacade = mock(A2aProjectWorkflowFacade.class);
    final A2aServerFacade a2aServerFacade = mock(A2aServerFacade.class);
    final ProjectDeploymentService projectDeploymentService = mock(ProjectDeploymentService.class);
    final ProjectDeploymentWorkflowService projectDeploymentWorkflowService =
        mock(ProjectDeploymentWorkflowService.class);
    final ProjectFacade projectFacade = mock(ProjectFacade.class);
    final ProjectService projectService = mock(ProjectService.class);
    final WorkflowService workflowService = mock(WorkflowService.class);
    final WorkspaceFacade workspaceFacade = mock(WorkspaceFacade.class);

    final A2aServerToolSupport a2aServerToolSupport = new A2aServerToolSupport(
        a2aProjectFacade, a2aProjectWorkflowFacade, a2aServerFacade, projectDeploymentService,
        projectDeploymentWorkflowService, projectFacade, projectService, workflowService, workspaceFacade);

    static ToolContext workspaceToolContext() {
        return new ToolContext(Map.of(AutomationToolInvocationContext.TOOL_CONTEXT_WORKSPACE_ID_KEY, WORKSPACE_ID));
    }

    A2aServer givenWorkspaceA2aServer(long a2aServerId) {
        A2aServer a2aServer = new A2aServer("Support agent", "Answers tickets", Environment.PRODUCTION);

        a2aServer.setId(a2aServerId);
        a2aServer.setWorkspaceId(WORKSPACE_ID);

        when(a2aServerFacade.getWorkspaceA2aServers(WORKSPACE_ID)).thenReturn(List.of(a2aServer));

        return a2aServer;
    }

    A2aProject givenA2aProject(long a2aServerId, long a2aProjectId, long projectId) {
        A2aProject a2aProject = new A2aProject(70L, a2aServerId, projectId);

        a2aProject.setId(a2aProjectId);

        when(a2aProjectFacade.getA2aServerA2aProjects(a2aServerId)).thenReturn(List.of(a2aProject));

        Project project = givenProject(projectId, WORKSPACE_ID);

        when(project.getName()).thenReturn("Tickets");

        ProjectDeployment projectDeployment = mock(ProjectDeployment.class);

        when(projectDeployment.getProjectVersion()).thenReturn(3);
        when(projectDeploymentService.getProjectDeployment(70L)).thenReturn(projectDeployment);

        return a2aProject;
    }

    A2aProjectWorkflow givenA2aProjectWorkflow(long a2aProjectId, long a2aProjectWorkflowId) {
        A2aProjectWorkflow a2aProjectWorkflow = new A2aProjectWorkflow(a2aProjectId, 80L);

        a2aProjectWorkflow.setId(a2aProjectWorkflowId);
        a2aProjectWorkflow.setSkillName("Triage ticket");

        when(a2aProjectWorkflowFacade.getA2aProjectA2aProjectWorkflows(a2aProjectId))
            .thenReturn(List.of(a2aProjectWorkflow));

        ProjectDeploymentWorkflow projectDeploymentWorkflow = mock(ProjectDeploymentWorkflow.class);

        when(projectDeploymentWorkflow.getWorkflowId()).thenReturn("workflow-1");
        when(projectDeploymentWorkflowService.getProjectDeploymentWorkflow(80L)).thenReturn(projectDeploymentWorkflow);

        givenWorkflow("workflow-1", "Triage");

        return a2aProjectWorkflow;
    }

    Project givenProject(long projectId, long workspaceId) {
        Project project = mock(Project.class);

        when(project.getId()).thenReturn(projectId);
        when(project.getWorkspaceId()).thenReturn(workspaceId);
        when(projectService.getProject(projectId)).thenReturn(project);

        return project;
    }

    void givenWorkflow(String workflowId, String label) {
        Workflow workflow = mock(Workflow.class);

        when(workflow.getLabel()).thenReturn(label);
        when(workflowService.getWorkflow(workflowId)).thenReturn(workflow);
    }
}
