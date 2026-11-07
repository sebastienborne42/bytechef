/*
 * Copyright 2025 ByteChef
 *
 * Licensed under the ByteChef Enterprise license (the "Enterprise License");
 * you may not use this file except in compliance with the Enterprise License.
 */

package com.bytechef.ee.platform.ai.stt.openai.config;

import com.bytechef.config.ApplicationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

/**
 * @version ee
 *
 * @author Ivica Cardic
 */
@Configuration
public class OpenAiSttProviderConfiguration {

    @Bean
    RestClient openAiSttRestClient(ApplicationProperties applicationProperties) {
        ApplicationProperties.Ai.Stt.OpenAi openAi = applicationProperties.getAi()
            .getStt()
            .getOpenAi();

        return RestClient.builder()
            .baseUrl(openAi.getBaseUrl())
            .build();
    }
}
