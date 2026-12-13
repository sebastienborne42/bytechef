/*
 * Copyright 2025 ByteChef
 *
 * Licensed under the ByteChef Enterprise license (the "Enterprise License");
 * you may not use this file except in compliance with the Enterprise License.
 */

package com.bytechef.ee.embedded.ai.mcp.tool;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import com.bytechef.ee.embedded.ai.mcp.facade.EmbeddedMcpServerFacade;
import com.bytechef.ee.embedded.ai.mcp.facade.McpAutomationProjectConfigurationFacade;
import com.bytechef.ee.embedded.ai.mcp.facade.McpIntegrationInstanceConfigurationFacade;
import com.bytechef.ee.embedded.ai.mcp.facade.McpIntegrationInstanceConfigurationWorkflowFacade;
import com.bytechef.ee.embedded.configuration.facade.AutomationProjectConfigurationFacade;
import com.bytechef.ee.embedded.configuration.facade.AutomationProjectFacade;
import com.bytechef.ee.embedded.configuration.facade.IntegrationInstanceConfigurationFacade;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.springframework.ai.tool.ToolCallback;

/**
 * @version ee
 *
 * @author Ivica Cardic
 */
class EmbeddedMcpServerToolCallbacksFactoryTest {

    static final List<String> READ_TOOL_NAMES = List.of(
        "getEmbeddedMcpServer", "listEmbeddedMcpServerAutomationProjectConfigurations",
        "listEmbeddedMcpServerIntegrationInstanceConfigurations", "listEmbeddedMcpServerCandidateConfigurations",
        "listEmbeddedMcpServerEligibleWorkflows");

    static final List<String> WRITE_ONLY_TOOL_NAMES = List.of(
        "updateEmbeddedMcpServer", "updateEmbeddedMcpToolEnabled",
        "setEmbeddedMcpAutomationProjectConfigurationWorkflows", "removeEmbeddedMcpAutomationProjectConfiguration",
        "setEmbeddedMcpIntegrationInstanceConfigurationWorkflows",
        "removeEmbeddedMcpIntegrationInstanceConfiguration");

    private final EmbeddedMcpServerToolCallbacksFactory embeddedMcpServerToolCallbacksFactory = createFactory();

    @Test
    void testReadToolCallbacksAreTheReadOnlyTools() {
        assertThat(toolNames(embeddedMcpServerToolCallbacksFactory.readToolCallbacks()))
            .containsExactlyElementsOf(READ_TOOL_NAMES);
    }

    @Test
    void testWriteToolCallbacksAddTheChangingToolsToTheReadTools() {
        assertThat(toolNames(embeddedMcpServerToolCallbacksFactory.writeToolCallbacks()))
            .containsExactlyInAnyOrderElementsOf(
                Stream.concat(READ_TOOL_NAMES.stream(), WRITE_ONLY_TOOL_NAMES.stream())
                    .toList());
    }

    @Test
    void testNoToolDeletesTheServerOrTouchesItsSecretKey() {
        assertThat(toolNames(embeddedMcpServerToolCallbacksFactory.writeToolCallbacks()))
            .noneMatch(name -> name.startsWith("delete"))
            .noneMatch(name -> name.contains("SecretKey"));
    }

    static EmbeddedMcpServerToolCallbacksFactory createFactory() {
        return new EmbeddedMcpServerToolCallbacksFactory(
            mock(AutomationProjectConfigurationFacade.class), mock(AutomationProjectFacade.class),
            mock(EmbeddedMcpServerFacade.class), mock(IntegrationInstanceConfigurationFacade.class),
            mock(McpAutomationProjectConfigurationFacade.class), mock(McpIntegrationInstanceConfigurationFacade.class),
            mock(McpIntegrationInstanceConfigurationWorkflowFacade.class));
    }

    static List<String> toolNames(List<ToolCallback> toolCallbacks) {
        return toolCallbacks.stream()
            .map(toolCallback -> toolCallback.getToolDefinition()
                .name())
            .toList();
    }
}
