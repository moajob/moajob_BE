package com.moajob.ai.application.port.out;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * POST /ai/extract-text 응답. text는 AI 쪽에서 30,000자까지 잘리고, 잘렸으면 truncated가 true다.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record AiExtractedText(String filename, String type, String text, int chars, boolean truncated) {

    public AiExtractedText {
        text = text == null ? "" : text;
    }
}
