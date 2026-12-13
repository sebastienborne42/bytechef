/*
 * Copyright 2025 ByteChef
 *
 * Licensed under the ByteChef Enterprise license (the "Enterprise License");
 * you may not use this file except in compliance with the Enterprise License.
 */

package com.bytechef.ee.embedded.ai.mcp.tool;

import static com.bytechef.ee.embedded.ai.mcp.tool.EmbeddedMcpServerToolTestUtils.readResult;
import static com.bytechef.ee.embedded.ai.mcp.tool.EmbeddedMcpServerToolTestUtils.toolContext;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import com.bytechef.ee.embedded.ai.mcp.facade.EmbeddedMcpServerFacade;
import com.bytechef.platform.configuration.domain.Environment;
import com.bytechef.test.extension.ObjectMapperSetupExtension;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

/**
 * @version ee
 *
 * @author Ivica Cardic
 */
@ExtendWith(ObjectMapperSetupExtension.class)
class GetEmbeddedMcpServerToolCallbackTest {

    private EmbeddedMcpServerFacade embeddedMcpServerFacade;
    private GetEmbeddedMcpServerToolCallback getEmbeddedMcpServerToolCallback;

    @BeforeEach
    void beforeEach() {
        embeddedMcpServerFacade = mock(EmbeddedMcpServerFacade.class);
        getEmbeddedMcpServerToolCallback = new GetEmbeddedMcpServerToolCallback(embeddedMcpServerFacade);
    }

    @Test
    void testRequiresTheServerId() {
        String result = getEmbeddedMcpServerToolCallback.call("{}", toolContext(Environment.DEVELOPMENT));

        assertThat(readResult(result).path("error")
            .asString()).contains("mcpServerId is required");
    }
}
