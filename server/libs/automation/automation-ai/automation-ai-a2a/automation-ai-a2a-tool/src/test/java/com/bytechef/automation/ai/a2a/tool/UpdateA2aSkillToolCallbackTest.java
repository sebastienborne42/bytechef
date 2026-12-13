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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.bytechef.automation.ai.a2a.domain.A2aProjectWorkflow;
import com.bytechef.commons.util.JsonUtils;
import com.bytechef.test.extension.ObjectMapperSetupExtension;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import tools.jackson.databind.JsonNode;

/**
 * @author Ivica Cardic
 */
@ExtendWith(ObjectMapperSetupExtension.class)
class UpdateA2aSkillToolCallbackTest {

    private final A2aServerToolFixture fixture = new A2aServerToolFixture();

    private final UpdateA2aSkillToolCallback updateA2aSkillToolCallback =
        new UpdateA2aSkillToolCallback(fixture.a2aProjectWorkflowFacade, fixture.a2aServerToolSupport);

    @Test
    void testDisablesTheSkillAndSetsItsName() {
        fixture.givenWorkspaceA2aServer(11L);
        fixture.givenA2aProject(11L, 21L, 31L);

        A2aProjectWorkflow a2aProjectWorkflow = fixture.givenA2aProjectWorkflow(21L, 41L);

        a2aProjectWorkflow.setEnabled(false);
        a2aProjectWorkflow.setSkillName("Classify ticket");

        when(fixture.a2aProjectWorkflowFacade.updateA2aProjectWorkflowEnabled(41L, false))
            .thenReturn(a2aProjectWorkflow);
        when(fixture.a2aProjectWorkflowFacade.updateA2aProjectWorkflowSkill(eq(41L), eq("Classify ticket"), isNull()))
            .thenReturn(a2aProjectWorkflow);

        JsonNode result = call(
            "{\"a2aServerId\":11,\"a2aProjectWorkflowId\":41,\"enabled\":false,\"skillName\":\"Classify ticket\"}");

        assertThat(result.get("enabled")
            .asBoolean()).isFalse();
        assertThat(result.get("skillName")
            .asString()).isEqualTo("Classify ticket");

        verify(fixture.a2aProjectWorkflowFacade).updateA2aProjectWorkflowEnabled(41L, false);
        verify(fixture.a2aProjectWorkflowFacade).updateA2aProjectWorkflowSkill(
            eq(41L), eq("Classify ticket"), isNull());
    }

    @Test
    void testOnlyTogglesTheSkillWhenNoTextIsSupplied() {
        fixture.givenWorkspaceA2aServer(11L);
        fixture.givenA2aProject(11L, 21L, 31L);

        A2aProjectWorkflow a2aProjectWorkflow = fixture.givenA2aProjectWorkflow(21L, 41L);

        when(fixture.a2aProjectWorkflowFacade.updateA2aProjectWorkflowEnabled(41L, true))
            .thenReturn(a2aProjectWorkflow);

        call("{\"a2aServerId\":11,\"a2aProjectWorkflowId\":41,\"enabled\":true}");

        verify(fixture.a2aProjectWorkflowFacade, never()).updateA2aProjectWorkflowSkill(anyLong(), any(), any());
    }

    @Test
    void testRefusesASkillOfAnotherServer() {
        fixture.givenWorkspaceA2aServer(11L);
        fixture.givenA2aProject(11L, 21L, 31L);
        fixture.givenA2aProjectWorkflow(21L, 41L);

        JsonNode result = call("{\"a2aServerId\":11,\"a2aProjectWorkflowId\":42,\"enabled\":false}");

        assertThat(result.get("error")
            .asString()).contains("Skill 42 does not belong to A2A server 11");

        verify(fixture.a2aProjectWorkflowFacade, never()).updateA2aProjectWorkflowEnabled(anyLong(), anyBoolean());
    }

    @Test
    void testRejectsAnUpdateWithoutFields() {
        JsonNode result = call("{\"a2aServerId\":11,\"a2aProjectWorkflowId\":41}");

        assertThat(result.get("error")
            .asString()).contains("at least one of enabled, skillName or skillDescription");
    }

    private JsonNode call(String toolInput) {
        return JsonUtils.readTree(
            updateA2aSkillToolCallback.call(toolInput, A2aServerToolFixture.workspaceToolContext()));
    }
}
