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

import com.bytechef.automation.ai.a2a.domain.A2aServer;
import com.bytechef.commons.util.JsonUtils;
import com.bytechef.test.extension.ObjectMapperSetupExtension;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.ai.chat.model.ToolContext;
import tools.jackson.databind.JsonNode;

/**
 * @author Ivica Cardic
 */
@ExtendWith(ObjectMapperSetupExtension.class)
class GetA2aServerToolCallbackTest {

    private final A2aServerToolFixture fixture = new A2aServerToolFixture();

    private final GetA2aServerToolCallback getA2aServerToolCallback =
        new GetA2aServerToolCallback(fixture.a2aServerToolSupport);

    @Test
    void testReturnsTheServerWithItsProjectsAndSkills() {
        fixture.givenWorkspaceA2aServer(11L);
        fixture.givenA2aProject(11L, 21L, 31L);
        fixture.givenA2aProjectWorkflow(21L, 41L);

        JsonNode result = call("{\"a2aServerId\":11}");

        JsonNode server = result.get("server");

        assertThat(server.get("id")
            .asLong()).isEqualTo(11L);
        assertThat(server.get("name")
            .asString()).isEqualTo("Support agent");
        assertThat(server.get("environment")
            .asString()).isEqualTo("PRODUCTION");

        JsonNode project = result.get("projects")
            .get(0);

        assertThat(project.get("a2aProjectId")
            .asLong()).isEqualTo(21L);
        assertThat(project.get("projectName")
            .asString()).isEqualTo("Tickets");
        assertThat(project.get("projectVersion")
            .asInt()).isEqualTo(3);

        JsonNode skill = project.get("skills")
            .get(0);

        assertThat(skill.get("a2aProjectWorkflowId")
            .asLong()).isEqualTo(41L);
        assertThat(skill.get("workflowId")
            .asString()).isEqualTo("workflow-1");
        assertThat(skill.get("workflowLabel")
            .asString()).isEqualTo("Triage");
        assertThat(skill.get("skillName")
            .asString()).isEqualTo("Triage ticket");
    }

    @Test
    void testNeverReturnsTheSecretKey() {
        A2aServer a2aServer = fixture.givenWorkspaceA2aServer(11L);

        String result = getA2aServerToolCallback.call(
            "{\"a2aServerId\":11}", A2aServerToolFixture.workspaceToolContext());

        assertThat(result).doesNotContain(a2aServer.getSecretKey(), "secretKey");
    }

    @Test
    void testRefusesAServerOutsideTheWorkspace() {
        fixture.givenWorkspaceA2aServer(11L);

        JsonNode result = call("{\"a2aServerId\":12}");

        assertThat(result.get("error")
            .asString()).isEqualTo(
                "A2A server 12 not found in this workspace. Check the id with listA2aServers.");
    }

    @Test
    void testRequiresTheServerId() {
        JsonNode result = call("{}");

        assertThat(result.get("error")
            .asString()).isEqualTo("a2aServerId is required");
    }

    @Test
    void testReportsAMissingWorkspaceContext() {
        String result = getA2aServerToolCallback.call("{\"a2aServerId\":11}", new ToolContext(Map.of()));

        JsonNode node = JsonUtils.readTree(result);

        assertThat(node.get("error")
            .asString()).isEqualTo(AbstractA2aServerToolCallback.WORKSPACE_UNAVAILABLE_MESSAGE);
    }

    private JsonNode call(String toolInput) {
        return JsonUtils.readTree(
            getA2aServerToolCallback.call(toolInput, A2aServerToolFixture.workspaceToolContext()));
    }
}
