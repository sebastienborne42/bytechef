/*
 * Copyright 2025 ByteChef
 *
 * Licensed under the ByteChef Enterprise license (the "Enterprise License");
 * you may not use this file except in compliance with the Enterprise License.
 */

package com.bytechef.ee.platform.ai.stt.openai;

import static org.assertj.core.api.Assertions.assertThat;

import com.bytechef.config.ApplicationProperties;
import com.bytechef.ee.platform.ai.stt.SttProvider.TranscribeRequest;
import com.bytechef.ee.platform.ai.stt.SttProvider.TranscriptResult;
import java.io.ByteArrayInputStream;
import java.util.Map;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;

/**
 * @version ee
 *
 * @author Ivica Cardic
 */
class OpenAiSttProviderTest {

    private MockWebServer mockWebServer;

    @BeforeEach
    void setUp() throws Exception {
        mockWebServer = new MockWebServer();

        mockWebServer.start();
    }

    @AfterEach
    void tearDown() throws Exception {
        mockWebServer.shutdown();
    }

    @Test
    void testTranscribePostsMultipartAndParsesResponse() throws InterruptedException {
        mockWebServer.enqueue(new MockResponse()
            .setHeader("Content-Type", "application/json")
            .setBody("{\"text\":\"hello world\",\"language\":\"english\",\"duration\":1.234}"));

        ApplicationProperties applicationProperties = new ApplicationProperties();

        applicationProperties.getAi()
            .getStt()
            .getOpenAi()
            .getOptions()
            .setModel("gpt-4o-mini-transcribe");

        OpenAiSttProvider provider = new OpenAiSttProvider(
            RestClient.builder()
                .baseUrl(mockWebServer.url("/")
                    .toString())
                .build(),
            applicationProperties);

        TranscriptResult result = provider.transcribe(new TranscribeRequest(
            new ByteArrayInputStream(new byte[] {
                1, 2, 3, 4
            }),
            "audio/webm", "en",
            Map.of("apiKey", "sk-test")));

        assertThat(result.text()).isEqualTo("hello world");
        assertThat(result.durationMs()).isEqualTo(1234L);
        assertThat(result.detectedLocale()).isEqualTo("english");

        RecordedRequest recorded = mockWebServer.takeRequest();

        assertThat(recorded.getMethod()).isEqualTo("POST");
        assertThat(recorded.getPath()).isEqualTo("/v1/audio/transcriptions");
        assertThat(recorded.getHeader("Authorization")).isEqualTo("Bearer sk-test");
        assertThat(recorded.getHeader("Content-Type")).startsWith("multipart/form-data");
    }

    @Test
    void testTranscribeStripsMimeTypeParametersFromFilename() throws InterruptedException {
        RecordedRequest recorded = transcribeWithMimeType("Audio/WebM;codecs=opus");

        assertThat(recorded.getBody()
            .readUtf8()).contains("filename=\"audio.webm\"");
    }

    @Test
    void testTranscribeFallsBackToBinFilenameWhenMimeTypeIsNull() throws InterruptedException {
        RecordedRequest recorded = transcribeWithMimeType(null);

        assertThat(recorded.getBody()
            .readUtf8()).contains("filename=\"audio.bin\"");
    }

    @Test
    void testGetKeyReturnsExpected() {
        OpenAiSttProvider provider = new OpenAiSttProvider(
            RestClient.builder()
                .build(),
            new ApplicationProperties());

        assertThat(provider.getKey()).isEqualTo("openai");
    }

    private RecordedRequest transcribeWithMimeType(@Nullable String mimeType) throws InterruptedException {
        mockWebServer.enqueue(new MockResponse()
            .setHeader("Content-Type", "application/json")
            .setBody("{\"text\":\"hello\"}"));

        ApplicationProperties applicationProperties = new ApplicationProperties();

        applicationProperties.getAi()
            .getStt()
            .getOpenAi()
            .getOptions()
            .setModel("gpt-4o-mini-transcribe");

        OpenAiSttProvider provider = new OpenAiSttProvider(
            RestClient.builder()
                .baseUrl(mockWebServer.url("/")
                    .toString())
                .build(),
            applicationProperties);

        provider.transcribe(new TranscribeRequest(
            new ByteArrayInputStream(new byte[] {
                1, 2, 3, 4
            }),
            mimeType, null, Map.of("apiKey", "sk-test")));

        return mockWebServer.takeRequest();
    }
}
