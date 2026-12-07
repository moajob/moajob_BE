package com.moajob.ai.application.port.out;

import java.util.List;
import java.util.Map;

/**
 * AI 서버(moajob_AI)를 부르는 출력 포트. 각 도메인의 서비스는 HTTP를 모르고 이 인터페이스만 쓴다.
 * 응답은 AI 서버 명세가 바뀔 수 있어 우선 Map으로 받고, 기능을 구현하면서 record로 바꾼다(recommend는 바꿈).
 */
public interface AiServerPort {

    /** F-03 맞춤 공고. 빠르다(1초 안쪽). limit은 1~200. */
    AiRecommendation recommend(AiProfile profile, int limit);

    /** F-04 공고 맞춤 이력서 수정. 수십 초 걸린다. */
    Map<String, Object> tailorResume(Map<String, Object> job, AiProfile profile, String resumeText);

    /** F-05 포트폴리오 피드백. portfolioText와 portfolioUrl 중 하나는 있어야 한다. job은 선택. */
    Map<String, Object> reviewPortfolio(String portfolioText, String portfolioUrl, Map<String, Object> job);

    /** F-07 희망 기업별 준비도. 빠르다. */
    Map<String, Object> companyReadiness(List<String> companies, AiProfile profile);

    /** F-07 희망 기업 맞춤 준비 계획. 20~40초 걸린다. */
    Map<String, Object> companyPlan(String company, AiProfile profile, String resumeText, String portfolioText);

    /** F-01 이력서·포트폴리오 파일에서 텍스트 추출. PDF, docx, hwp, txt, md / 10MB 이하. */
    String extractText(String filename, byte[] content);
}
