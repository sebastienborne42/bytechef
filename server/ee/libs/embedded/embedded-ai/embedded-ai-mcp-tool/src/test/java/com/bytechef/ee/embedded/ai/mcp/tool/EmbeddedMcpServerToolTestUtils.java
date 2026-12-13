/*
 * Copyright 2025 ByteChef
 *
 * Licensed under the ByteChef Enterprise license (the "Enterprise License");
 * you may not use this file except in compliance with the Enterprise License.
 */

package com.bytechef.ee.embedded.ai.mcp.tool;

import com.bytechef.ai.tool.context.ScopedToolContextKeys;
import com.bytechef.commons.util.JsonUtils;
import com.bytechef.platform.configuration.domain.Environment;
import com.bytechef.platform.constant.PlatformType;
import com.bytechef.platform.mcp.domain.McpServer;
import java.util.Map;
import org.springframework.ai.chat.model.ToolContext;
import tools.jackson.databind.JsonNode;

/**
 * @version ee
 *
 * @author Ivica Cardic
 */
final class EmbeddedMcpServerToolTestUtils {

    private EmbeddedMcpServerToolTestUtils() {
    }

    static McpServer mcpServer(long id, Environment environment) {
        McpServer mcpServer = new McpServer("Support", PlatformType.EMBEDDED, environment, true);

        mcpServer.setId(id);

        return mcpServer;
    }

    static ToolContext toolContext(Environment environment) {
        return new ToolContext(
            Map.of(ScopedToolContextKeys.TOOL_CONTEXT_ENVIRONMENT_ID_KEY, (long) environment.ordinal()));
    }

    static JsonNode readResult(String result) {
        return JsonUtils.readTree(result);
    }
}
