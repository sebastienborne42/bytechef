/*
 * Copyright 2025 ByteChef
 *
 * Licensed under the ByteChef Enterprise license (the "Enterprise License");
 * you may not use this file except in compliance with the Enterprise License.
 */

package com.bytechef.ee.platform.ai.stt.openai;

import com.bytechef.config.ApplicationProperties;
import com.bytechef.ee.platform.ai.stt.SttProvider;
import edu.umd.cs.findbugs.annotations.SuppressFBWarnings;
import java.io.IOException;
import java.util.Locale;
import org.apache.commons.lang3.StringUtils;
import org.jspecify.annotations.Nullable;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;

/**
 * @version ee
 *
 * @author Ivica Cardic
 */
@Component
@ConditionalOnProperty(prefix = "bytechef.ai.stt", name = "provider", havingValue = "openai", matchIfMissing = true)
public class OpenAiSttProvider implements SttProvider {

    public static final String KEY = "openai";

    private final RestClient restClient;

    private final String model;

    @SuppressFBWarnings("EI_EXPOSE_REP2")
    public OpenAiSttProvider(RestClient openAiSttRestClient, ApplicationProperties applicationProperties) {
        this.restClient = openAiSttRestClient;
        this.model = applicationProperties.getAi()
            .getStt()
            .getOpenAi()
            .getOptions()
            .getModel();
    }

    @Override
    public String getKey() {
        return KEY;
    }

    @Override
    public TranscriptResult transcribe(TranscribeRequest request) {
        String apiKey = (String) request.connectionParameters()
            .getOrDefault("apiKey", "");

        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();

        body.add("file", new InputStreamResource(request.audio()) {
            @Override
            public String getFilename() {
                return "audio." + extension(request.mimeType());
            }

            @Override
            public long contentLength() throws IOException {
                return -1;
            }
        });
        body.add("model", model);

        if (StringUtils.isNotBlank(request.locale())) {
            body.add("language", request.locale());
        }

        OpenAiResponse response = restClient.post()
            .uri("/v1/audio/transcriptions")
            .header(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey)
            .contentType(MediaType.MULTIPART_FORM_DATA)
            .body(body)
            .retrieve()
            .body(OpenAiResponse.class);

        if (response == null) {
            throw new IllegalStateException("Empty response from OpenAI STT");
        }

        long durationMs = response.duration == null ? 0L : Math.round(response.duration * 1000);

        return new TranscriptResult(response.text, durationMs, response.language);
    }

    private static String extension(@Nullable String mimeType) {
        if (mimeType == null) {
            return "bin";
        }

        String baseType = StringUtils.substringBefore(mimeType, ';');

        baseType = StringUtils.lowerCase(baseType.strip(), Locale.ROOT);

        return switch (baseType) {
            case "audio/webm" -> "webm";
            case "audio/mp4" -> "mp4";
            case "audio/wav" -> "wav";
            case "audio/mpeg" -> "mp3";
            case "audio/ogg" -> "ogg";
            default -> "bin";
        };
    }

    @SuppressWarnings("PMD")
    private static final class OpenAiResponse {
        public String text;
        public String language;
        public Double duration;
    }
}
