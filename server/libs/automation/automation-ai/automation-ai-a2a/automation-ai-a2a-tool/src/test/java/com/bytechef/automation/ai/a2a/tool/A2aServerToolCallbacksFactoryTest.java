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

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.ai.tool.ToolCallback;

/**
 * @author Ivica Cardic
 */
class A2aServerToolCallbacksFactoryTest {

    private final A2aServerToolFixture fixture = new A2aServerToolFixture();

    private final A2aServerToolCallbacksFactory a2aServerToolCallbacksFactory = new A2aServerToolCallbacksFactory(
        fixture.a2aProjectFacade, fixture.a2aProjectWorkflowFacade, fixture.a2aServerFacade,
        fixture.a2aServerToolSupport);

    @Test
    void testReadToolCallbacksAreReadOnly() {
        assertThat(toolNames(a2aServerToolCallbacksFactory.readToolCallbacks()))
            .containsExactly("listA2aServers", "getA2aServer", "listA2aEligibleProjects", "listA2aEligibleWorkflows");
    }

    @Test
    void testWriteToolCallbacksAddTheWriteToolsToTheReadTools() {
        assertThat(toolNames(a2aServerToolCallbacksFactory.writeToolCallbacks()))
            .containsExactly(
                "listA2aServers", "getA2aServer", "listA2aEligibleProjects", "listA2aEligibleWorkflows",
                "updateA2aServer", "createA2aProject", "updateA2aProject", "deleteA2aProject", "updateA2aSkill");
    }

    @Test
    void testNoToolDeletesTheServerOrReadsTheSecretKey() {
        assertThat(toolNames(a2aServerToolCallbacksFactory.writeToolCallbacks()))
            .doesNotContain("deleteA2aServer", "getA2aServerSecretKey");
    }

    private static List<String> toolNames(List<ToolCallback> toolCallbacks) {
        return toolCallbacks.stream()
            .map(toolCallback -> toolCallback.getToolDefinition()
                .name())
            .toList();
    }
}
