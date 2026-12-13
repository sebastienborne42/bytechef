/*
 * Copyright 2025 ByteChef
 *
 * Licensed under the ByteChef Enterprise license (the "Enterprise License");
 * you may not use this file except in compliance with the Enterprise License.
 */

package com.bytechef.ee.embedded.ai.mcp.tool;

import static org.assertj.core.api.Assertions.assertThat;

import com.bytechef.ai.copilot.util.Mode;
import org.junit.jupiter.api.Test;

/**
 * @version ee
 *
 * @author Ivica Cardic
 */
class EmbeddedMcpServerAgentTypeTest {

    @Test
    void testAgentIdsFollowTheSourceAndMode() {
        assertThat(EmbeddedMcpServerAgentType.MCP_SERVER_EMBEDDED_ASK.key()).isEqualTo("mcp_server_embedded_ask");
        assertThat(EmbeddedMcpServerAgentType.MCP_SERVER_EMBEDDED_BUILD.key())
            .isEqualTo("mcp_server_embedded_build");
        assertThat(EmbeddedMcpServerCopilotSource.MCP_SERVER_EMBEDDED.agentId(Mode.BUILD))
            .isEqualTo(EmbeddedMcpServerAgentType.MCP_SERVER_EMBEDDED_BUILD.key());
    }

    @Test
    void testNoEmbeddedMcpServerAgentTypeIsAFallback() {
        assertThat(EmbeddedMcpServerAgentType.values()).noneMatch(EmbeddedMcpServerAgentType::isFallback);
    }

    @Test
    void testProviderRegistersTheSourceAndBothAgentTypes() {
        EmbeddedMcpServerAgentTypeProvider embeddedMcpServerAgentTypeProvider =
            new EmbeddedMcpServerAgentTypeProvider();

        assertThat(embeddedMcpServerAgentTypeProvider.sources())
            .containsExactly(EmbeddedMcpServerCopilotSource.MCP_SERVER_EMBEDDED);
        assertThat(embeddedMcpServerAgentTypeProvider.agentTypes())
            .containsExactlyInAnyOrder(EmbeddedMcpServerAgentType.values());
    }
}
