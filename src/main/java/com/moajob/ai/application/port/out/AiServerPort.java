package com.moajob.ai.application.port.out;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * AI 서버(moajob_AI)를 부르는 출력 포트. 각 도메인의 서비스는 HTTP를 모르고 이 인터페이스만 쓴다.
 * 응답은 record로 받는다. 공고(getJob)만 /ai/resume 등에 그대로 넘기기 위해 Map으로 둔다.
 */
public interface AiServerPort {

    /** F-03 맞춤 공고. 빠르다(1초 안쪽). limit은 1~200. */
    AiRecommendation recommend(AiProfile profile, int limit);

    /**
     * 공고 한 건(GET /jobs/{id}). 없으면 빈 값. 응답은 /ai/resume 등에 그대로 넘길 수 있어 Map으로 둔다.
     * 공고 원본은 AI 쪽 DynamoDB에 있어 BE는 AI를 거쳐 읽는다.
     */
    Optional<Map<String, Object>> getJob(String jobId);

    /** F-04 공고 맞춤 이력서 수정. Claude를 불러 수십 초 걸린다. job은 getJob 결과를 그대로 넣는다. */
    AiTailoredResume tailorResume(Map<String, Object> job, AiProfile profile, String resumeText);

    /**
     * F-05 포트폴리오 피드백. Claude를 불러 수십 초 걸린다. portfolioText와 portfolioUrl(공개 GitHub) 중 하나는 있어야 하고,
     * job(getJob 결과)은 선택. 저장소를 못 읽으면 AI가 400을 주는데 사용자 입력 탓이라 INVALID_REQUEST(400)로 AI 문구를 담아 던진다.
     */
    AiPortfolioReview reviewPortfolio(String portfolioText, String portfolioUrl, Map<String, Object> job);

    /** F-07 희망 기업별 준비도. Claude를 부르지 않아 빠르다. companies는 1~10개. */
    AiCompanyReadiness companyReadiness(List<String> companies, AiProfile profile);

    /**
     * F-07 희망 기업 맞춤 준비 계획. Claude를 불러 20~40초 걸린다. resumeText·portfolioText는 없으면 null.
     * 그 회사 공고가 하나도 없으면 AI가 400을 주는데, 이건 사용자가 고른 회사 탓이라 INVALID_REQUEST(400)로 AI 문구를 담아 던진다.
     */
    AiCompanyPlan companyPlan(String company, AiProfile profile, String resumeText, String portfolioText);

    /**
     * F-01 이력서·포트폴리오 파일에서 텍스트 추출. PDF, docx, hwp, txt, md / 10MB 이하.
     * 파일 자체가 문제(지원 안 하는 형식, 스캔 PDF, 암호)면 AI가 400을 주고, 이건 사용자 잘못이라
     * AI_SERVER_ERROR(502)가 아니라 INVALID_REQUEST(400)로 AI의 안내 문구를 그대로 담아 던진다.
     */
    AiExtractedText extractText(String filename, byte[] content);
}
