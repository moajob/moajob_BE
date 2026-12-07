package com.moajob.ai.application.port.out;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;

/**
 * POST /ai/resume 응답(moajob_AI docs/API.md).
 * unverifiedSkills: 이력서·프로필에 없던 기술이 결과에 들어갔다는 경고. BE는 지우거나 고치지 않고 그대로 넘긴다.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record AiTailoredResume(
        String tailoredResume,
        List<Change> changes,
        List<String> emphasizedSkills,
        List<String> missingRequirements,
        List<String> unverifiedSkills) {

    public AiTailoredResume {
        tailoredResume = tailoredResume == null ? "" : tailoredResume;
        changes = changes == null ? List.of() : List.copyOf(changes);
        emphasizedSkills = emphasizedSkills == null ? List.of() : List.copyOf(emphasizedSkills);
        missingRequirements = missingRequirements == null ? List.of() : List.copyOf(missingRequirements);
        unverifiedSkills = unverifiedSkills == null ? List.of() : List.copyOf(unverifiedSkills);
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Change(String section, String before, String after, String reason) {
    }
}
