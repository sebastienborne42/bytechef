/*
 * Copyright 2025 ByteChef
 *
 * Licensed under the ByteChef Enterprise license (the "Enterprise License");
 * you may not use this file except in compliance with the Enterprise License.
 */

package com.bytechef.ee.platform.ai.stt.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.bytechef.config.ApplicationProperties;
import com.bytechef.ee.platform.ai.stt.SttProvider;
import com.bytechef.ee.platform.ai.stt.SttProvider.TranscribeRequest;
import com.bytechef.ee.platform.ai.stt.SttProvider.TranscriptResult;
import com.bytechef.exception.ConfigurationException;
import java.io.ByteArrayInputStream;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;

/**
 * @version ee
 *
 * @author Ivica Cardic
 */
class TranscribeServiceTest {

    @Test
    void testTranscribeSelectsConfiguredProviderAndSuppliesApiKey() {
        ApplicationProperties applicationProperties = mock(ApplicationProperties.class, RETURNS_DEEP_STUBS);

        when(applicationProperties.getAi()
            .getStt()
            .getProvider()).thenReturn(ApplicationProperties.Ai.Stt.Provider.OPENAI);
        when(applicationProperties.getAi()
            .getProvider()
            .getOpenAi()
            .getApiKey()).thenReturn("sk-test");

        AtomicReference<TranscribeRequest> captured = new AtomicReference<>();

        SttProvider openAiProvider = new SttProvider() {

            @Override
            public String getKey() {
                return "openai";
            }

            @Override
            public TranscriptResult transcribe(TranscribeRequest request) {
                captured.set(request);

                return new TranscriptResult("hello world", 1200, "en");
            }
        };

        TranscribeServiceImpl transcribeService = new TranscribeServiceImpl(
            applicationProperties, List.of(openAiProvider));

        TranscriptResult result = transcribeService.transcribe(
            1L, new ByteArrayInputStream(new byte[] {
                1, 2, 3
            }), "audio/webm", "en");

        assertThat(result.text()).isEqualTo("hello world");
        assertThat(captured.get()
            .connectionParameters()).containsEntry("apiKey", "sk-test");
        assertThat(captured.get()
            .mimeType()).isEqualTo("audio/webm");
    }

    @Test
    void testTranscribeThrowsConfigurationExceptionWhenOpenAiApiKeyIsMissing() {
        ApplicationProperties applicationProperties = mock(ApplicationProperties.class, RETURNS_DEEP_STUBS);

        when(applicationProperties.getAi()
            .getStt()
            .getProvider()).thenReturn(ApplicationProperties.Ai.Stt.Provider.OPENAI);
        when(applicationProperties.getAi()
            .getProvider()
            .getOpenAi()
            .getApiKey()).thenReturn(" ");

        SttProvider openAiProvider = mock(SttProvider.class);

        when(openAiProvider.getKey()).thenReturn("openai");

        TranscribeServiceImpl transcribeService = new TranscribeServiceImpl(
            applicationProperties, List.of(openAiProvider));

        assertThatExceptionOfType(ConfigurationException.class)
            .isThrownBy(
                () -> transcribeService.transcribe(1L, new ByteArrayInputStream(new byte[0]), "audio/webm", null))
            .withMessageContaining("bytechef.ai.provider.openai.api-key");

        verify(openAiProvider, never()).transcribe(any());
    }

    @Test
    void testTranscribeThrowsWhenConfiguredProviderIsUnavailable() {
        ApplicationProperties applicationProperties = mock(ApplicationProperties.class, RETURNS_DEEP_STUBS);

        when(applicationProperties.getAi()
            .getStt()
            .getProvider()).thenReturn(ApplicationProperties.Ai.Stt.Provider.OPENAI);

        TranscribeServiceImpl transcribeService = new TranscribeServiceImpl(applicationProperties, List.of());

        assertThatExceptionOfType(IllegalStateException.class).isThrownBy(
            () -> transcribeService.transcribe(1L, new ByteArrayInputStream(new byte[0]), "audio/webm", null));
    }
}
