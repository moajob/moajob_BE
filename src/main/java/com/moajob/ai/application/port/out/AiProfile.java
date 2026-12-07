package com.moajob.ai.application.port.out;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

/** AI 서버의 Profile 형식(moajob_AI docs/API.md). 필드 이름은 AI 서버 쪽 JSON 키에 맞춘다. */
public record AiProfile(
        String name,
        List<String> skills,
        int years,
        @JsonProperty("desired_roles") List<String> desiredRoles,
        List<String> locations,
        @JsonProperty("wish_companies") List<String> wishCompanies) {
}
