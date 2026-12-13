/*
 * Copyright 2025 ByteChef
 *
 * Licensed under the ByteChef Enterprise license (the "Enterprise License");
 * you may not use this file except in compliance with the Enterprise License.
 */

package com.bytechef.ee.embedded.ai.mcp.tool;

import static com.bytechef.ee.embedded.ai.mcp.tool.EmbeddedMcpServerToolTestUtils.mcpServer;
import static com.bytechef.ee.embedded.ai.mcp.tool.EmbeddedMcpServerToolTestUtils.readResult;
import static com.bytechef.ee.embedded.ai.mcp.tool.EmbeddedMcpServerToolTestUtils.toolContext;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.bytechef.ee.embedded.ai.mcp.facade.EmbeddedMcpServerFacade;
import com.bytechef.platform.configuration.domain.Environment;
import com.bytechef.platform.mcp.domain.McpServer;
import com.bytechef.test.extension.ObjectMapperSetupExtension;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

/**
 * @version ee
 *
 * @author Ivica Cardic
 */
@ExtendWith(ObjectMapperSetupExtension.class)
class UpdateEmbeddedMcpServerToolCallbackTest {

    private EmbeddedMcpServerFacade embeddedMcpServerFacade;
    private UpdateEmbeddedMcpServerToolCallback updateEmbeddedMcpServerToolCallback;

    @BeforeEach
    void beforeEach() {
        embeddedMcpServerFacade = mock(EmbeddedMcpServerFacade.class);
        updateEmbeddedMcpServerToolCallback = new UpdateEmbeddedMcpServerToolCallback(embeddedMcpServerFacade);

        when(embeddedMcpServerFacade.getEmbeddedMcpServers())
            .thenReturn(List.of(mcpServer(7L, Environment.STAGING)));
    }

    @Test
    void testPassesOnlyTheSuppliedSettings() {
        McpServer updatedMcpServer = mcpServer(7L, Environment.STAGING);

        updatedMcpServer.setEnabled(false);

        when(embeddedMcpServerFacade.updateEmbeddedMcpServer(7L, null, false, null, null))
            .thenReturn(updatedMcpServer);

        String result = updateEmbeddedMcpServerToolCallback.call(
            "{\"mcpServerId\": 7, \"enabled\": false}", toolContext(Environment.STAGING));

        assertThat(readResult(result).path("enabled")
            .asBoolean()).isFalse();
        assertThat(result).doesNotContain(updatedMcpServer.getSecretKey());
        verify(embeddedMcpServerFacade).updateEmbeddedMcpServer(7L, null, false, null, null);
    }

    @Test
    void testRequiresAtLeastOneSetting() {
        String result = updateEmbeddedMcpServerToolCallback.call(
            "{\"mcpServerId\": 7}", toolContext(Environment.STAGING));

        assertThat(readResult(result).path("error")
            .asString()).contains("Supply at least one of");
        verify(embeddedMcpServerFacade, never()).updateEmbeddedMcpServer(anyLong(), any(), any(), any(), any());
    }

    @Test
    void testRejectsANonBooleanSetting() {
        String result = updateEmbeddedMcpServerToolCallback.call(
            "{\"mcpServerId\": 7, \"enabled\": \"yes\"}", toolContext(Environment.STAGING));

        assertThat(readResult(result).path("error")
            .asString()).contains("enabled must be true or false");
    }
}
