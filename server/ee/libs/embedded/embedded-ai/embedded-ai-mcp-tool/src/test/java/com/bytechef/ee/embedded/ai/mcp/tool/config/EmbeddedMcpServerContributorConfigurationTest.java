/*
 * Copyright 2025 ByteChef
 *
 * Licensed under the ByteChef Enterprise license (the "Enterprise License");
 * you may not use this file except in compliance with the Enterprise License.
 */

package com.bytechef.ee.embedded.ai.mcp.tool.config;

import static com.bytechef.ee.embedded.ai.mcp.tool.config.EmbeddedMcpServerAgentConfigurationTest.createFactory;
import static com.bytechef.ee.embedded.ai.mcp.tool.config.EmbeddedMcpServerAgentConfigurationTest.toolNames;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.bytechef.ai.mcp.server.spi.McpServerToolCallbackContributor;
import com.bytechef.ai.tool.AgentToolCallbackContributor;
import com.bytechef.ai.tool.AgentToolScope;
import com.bytechef.ai.tool.ContributedToolCallback;
import com.bytechef.ai.tool.EnvironmentScopedToolCallback;
import com.bytechef.ee.embedded.ai.mcp.tool.EmbeddedMcpServerToolCallbacksFactory;
import com.bytechef.platform.constant.PlatformType;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.beans.factory.ObjectProvider;

/**
 * @version ee
 *
 * @author Ivica Cardic
 */
class EmbeddedMcpServerContributorConfigurationTest {

    @Test
    void testAiHubAskGetsOnlyTheReadTools() {
        List<ContributedToolCallback> contributedToolCallbacks = agentContributor(present())
            .getToolCallbacks(AgentToolScope.AI_HUB_ASK);

        assertThat(contributedToolNames(contributedToolCallbacks)).hasSize(5)
            .allMatch(name -> name.startsWith("get") || name.startsWith("list"));
    }

    @Test
    void testAiHubGetsTheWriteToolsWithApprovalOnTheRemoveTools() {
        List<ContributedToolCallback> contributedToolCallbacks = agentContributor(present())
            .getToolCallbacks(AgentToolScope.AI_HUB);

        assertThat(contributedToolNames(contributedToolCallbacks)).hasSize(11);
        assertThat(contributedToolCallbacks)
            .filteredOn(ContributedToolCallback::approvalRequired)
            .extracting(contributedToolCallback -> contributedToolCallback.toolCallback()
                .getToolDefinition()
                .name())
            .containsExactlyInAnyOrder(
                "removeEmbeddedMcpAutomationProjectConfiguration",
                "removeEmbeddedMcpIntegrationInstanceConfiguration");
    }

    @Test
    void testAbsentFactoryContributesNothing() {
        assertThat(agentContributor(absent()).getToolCallbacks(AgentToolScope.AI_HUB)).isEmpty();
        assertThat(mcpContributor(absent()).getToolCallbacks()).isEmpty();
    }

    @Test
    void testManagementMcpGetsEnvironmentScopedWriteToolsForEmbeddedAdminsOnly() {
        McpServerToolCallbackContributor mcpServerToolCallbackContributor = mcpContributor(present());

        List<ToolCallback> toolCallbacks = mcpServerToolCallbackContributor.getToolCallbacks();

        assertThat(toolCallbacks).hasSize(11)
            .allMatch(EnvironmentScopedToolCallback.class::isInstance);
        assertThat(toolNames(toolCallbacks)).contains("updateEmbeddedMcpServer");
        assertThat(mcpServerToolCallbackContributor.getPlatformTypes("getEmbeddedMcpServer"))
            .containsExactly(PlatformType.EMBEDDED);
        assertThat(mcpServerToolCallbackContributor.isAdminRequired("getEmbeddedMcpServer")).isTrue();
        assertThat(mcpServerToolCallbackContributor.getInstructions(Set.of("getEmbeddedMcpServer"))).hasSize(1);
        assertThat(mcpServerToolCallbackContributor.getInstructions(Set.of("listProjects"))).isEmpty();
    }

    private static AgentToolCallbackContributor agentContributor(
        ObjectProvider<EmbeddedMcpServerToolCallbacksFactory> provider) {

        EmbeddedMcpServerAgentToolCallbackContributorConfiguration configuration =
            new EmbeddedMcpServerAgentToolCallbackContributorConfiguration();

        return configuration.embeddedMcpServerAgentToolCallbackContributor(provider);
    }

    private static McpServerToolCallbackContributor mcpContributor(
        ObjectProvider<EmbeddedMcpServerToolCallbacksFactory> provider) {

        EmbeddedMcpServerMcpContributorConfiguration configuration = new EmbeddedMcpServerMcpContributorConfiguration();

        return configuration.embeddedMcpServerMcpContributor(provider);
    }

    private static List<String> contributedToolNames(List<ContributedToolCallback> contributedToolCallbacks) {
        return contributedToolCallbacks.stream()
            .map(contributedToolCallback -> contributedToolCallback.toolCallback()
                .getToolDefinition()
                .name())
            .toList();
    }

    @SuppressWarnings("unchecked")
    private static ObjectProvider<EmbeddedMcpServerToolCallbacksFactory> present() {
        ObjectProvider<EmbeddedMcpServerToolCallbacksFactory> provider = mock(ObjectProvider.class);

        when(provider.getIfAvailable()).thenReturn(createFactory());

        return provider;
    }

    @SuppressWarnings("unchecked")
    private static ObjectProvider<EmbeddedMcpServerToolCallbacksFactory> absent() {
        return mock(ObjectProvider.class);
    }
}
