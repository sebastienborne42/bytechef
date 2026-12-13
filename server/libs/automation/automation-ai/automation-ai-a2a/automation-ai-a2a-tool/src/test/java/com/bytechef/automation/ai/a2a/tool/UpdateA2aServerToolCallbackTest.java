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
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.bytechef.automation.ai.a2a.domain.A2aServer;
import com.bytechef.commons.util.JsonUtils;
import com.bytechef.test.extension.ObjectMapperSetupExtension;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.security.access.AccessDeniedException;
import tools.jackson.databind.JsonNode;

/**
 * @author Ivica Cardic
 */
@ExtendWith(ObjectMapperSetupExtension.class)
class UpdateA2aServerToolCallbackTest {

    private final A2aServerToolFixture fixture = new A2aServerToolFixture();

    private final UpdateA2aServerToolCallback updateA2aServerToolCallback =
        new UpdateA2aServerToolCallback(fixture.a2aServerFacade, fixture.a2aServerToolSupport);

    @Test
    void testDisablesTheServerLeavingTheOtherFieldsUnchanged() {
        A2aServer a2aServer = fixture.givenWorkspaceA2aServer(11L);

        a2aServer.setEnabled(false);

        when(fixture.a2aServerFacade.updateA2aServer(eq(11L), isNull(), isNull(), eq(false), isNull()))
            .thenReturn(a2aServer);

        JsonNode result = call("{\"a2aServerId\":11,\"enabled\":false}");

        assertThat(result.get("id")
            .asLong()).isEqualTo(11L);
        assertThat(result.get("enabled")
            .asBoolean()).isFalse();

        verify(fixture.a2aServerFacade).updateA2aServer(eq(11L), isNull(), isNull(), eq(false), isNull());
    }

    @Test
    void testRefusesAServerOutsideTheWorkspace() {
        fixture.givenWorkspaceA2aServer(11L);

        JsonNode result = call("{\"a2aServerId\":12,\"name\":\"Other\"}");

        assertThat(result.get("error")
            .asString()).contains("A2A server 12 not found in this workspace");

        verify(fixture.a2aServerFacade, never()).updateA2aServer(anyLong(), any(), any(), any(), any());
    }

    @Test
    void testRejectsAnUpdateWithoutFields() {
        JsonNode result = call("{\"a2aServerId\":11}");

        assertThat(result.get("error")
            .asString()).contains("at least one of name, description, enabled or authenticationRequired");
    }

    @Test
    void testRejectsABlankName() {
        JsonNode result = call("{\"a2aServerId\":11,\"name\":\" \"}");

        assertThat(result.get("error")
            .asString()).isEqualTo("name must not be blank");
    }

    @Test
    void testReportsADeniedUpdateWithoutTheExceptionText() {
        fixture.givenWorkspaceA2aServer(11L);

        when(fixture.a2aServerFacade.updateA2aServer(eq(11L), isNull(), isNull(), isNull(), eq(false)))
            .thenThrow(new AccessDeniedException("denied for user 9 in schema bytechef_000001"));

        String result = updateA2aServerToolCallback.call(
            "{\"a2aServerId\":11,\"authenticationRequired\":false}", A2aServerToolFixture.workspaceToolContext());

        assertThat(JsonUtils.readTree(result)
            .get("error")
            .asString()).isEqualTo(AbstractA2aServerToolCallback.ACCESS_DENIED_MESSAGE);
        assertThat(result).doesNotContain("bytechef_000001");
    }

    private JsonNode call(String toolInput) {
        return JsonUtils.readTree(
            updateA2aServerToolCallback.call(toolInput, A2aServerToolFixture.workspaceToolContext()));
    }
}
