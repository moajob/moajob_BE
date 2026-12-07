package com.moajob.resume.domain;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

/**
 * 공고 하나에 맞춰 이력서를 고친 결과 한 건. 이력서는 개인정보라 원본은 저장하지 않고 결과만 남긴다.
 *
 * @param id               저장 전에는 null
 * @param tailoredResume   수정된 이력서(마크다운)
 * @param unverifiedSkills 이력서·프로필에 없던 기술이 결과에 들어갔다는 AI 경고. 가공하지 않고 그대로 보관·전달한다
 */
public record ResumeTailoring(
        Long id,
        Long userId,
        String jobId,
        String jobTitle,
        String company,
        String tailoredResume,
        List<ResumeChange> changes,
        List<String> emphasizedSkills,
        List<String> missingRequirements,
        List<String> unverifiedSkills,
        Instant createdAt) {

    public ResumeTailoring {
        Objects.requireNonNull(userId, "userId");
        Objects.requireNonNull(jobId, "jobId");
        Objects.requireNonNull(createdAt, "createdAt");
        tailoredResume = tailoredResume == null ? "" : tailoredResume;
        changes = changes == null ? List.of() : List.copyOf(changes);
        emphasizedSkills = emphasizedSkills == null ? List.of() : List.copyOf(emphasizedSkills);
        missingRequirements = missingRequirements == null ? List.of() : List.copyOf(missingRequirements);
        unverifiedSkills = unverifiedSkills == null ? List.of() : List.copyOf(unverifiedSkills);
    }

    public boolean isOwnedBy(Long requesterId) {
        return userId.equals(requesterId);
    }

    /** 고친 부분 하나. before는 원문, after는 수정문이다. */
    public record ResumeChange(String section, String before, String after, String reason) {
    }
}
