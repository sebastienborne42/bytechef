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

import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * @author Ivica Cardic
 */
class A2aServerAgentTypeTest {

    @Test
    void testKeysAreTheSourceIdWithTheMode() {
        assertThat(A2aServerAgentType.A2A_SERVER_ASK.key()).isEqualTo("a2a_server_ask");
        assertThat(A2aServerAgentType.A2A_SERVER_BUILD.key()).isEqualTo("a2a_server_build");
    }

    @Test
    void testKeysAreUnique() {
        List<String> keys = Arrays.stream(A2aServerAgentType.values())
            .map(A2aServerAgentType::key)
            .toList();

        assertThat(keys).doesNotHaveDuplicates();
    }

    @Test
    void testNoA2aServerAgentTypeIsAFallback() {
        assertThat(A2aServerAgentType.values()).noneMatch(A2aServerAgentType::isFallback);
    }

    @Test
    void testProviderRegistersTheA2aServerSourceAndAgentTypes() {
        A2aServerAgentTypeProvider a2aServerAgentTypeProvider = new A2aServerAgentTypeProvider();

        assertThat(a2aServerAgentTypeProvider.sources()).containsExactly(A2aServerCopilotSource.A2A_SERVER);
        assertThat(a2aServerAgentTypeProvider.agentTypes())
            .containsExactlyInAnyOrder(A2aServerAgentType.A2A_SERVER_ASK, A2aServerAgentType.A2A_SERVER_BUILD);
    }
}
