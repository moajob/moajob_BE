package com.moajob.ai.adapter.out;

import com.moajob.ai.application.port.out.AiCompanyPlan;
import com.moajob.ai.application.port.out.AiCompanyReadiness;
import com.moajob.ai.application.port.out.AiExtractedText;
import com.moajob.ai.application.port.out.AiPortfolioReview;
import com.moajob.ai.application.port.out.AiProfile;
import com.moajob.ai.application.port.out.AiRecommendation;
import com.moajob.ai.application.port.out.AiServerPort;
import com.moajob.ai.application.port.out.AiTailoredResume;
import com.moajob.global.error.BusinessException;
import com.moajob.global.error.ErrorCode;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

@Component
public class AiServerHttpAdapter implements AiServerPort {

    private static final ParameterizedTypeReference<Map<String, Object>> MAP = new ParameterizedTypeReference<>() {
    };

    private final RestClient client;

    public AiServerHttpAdapter(RestClient aiRestClient) {
        this.client = aiRestClient;
    }

    @Override
    public AiRecommendation recommend(AiProfile profile, int limit) {
        AiRecommendation res = call(() -> client.post()
                .uri("/ai/recommend")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("profile", profile, "limit", limit))
                .retrieve()
                .body(AiRecommendation.class));
        return res == null ? new AiRecommendation(0, List.of()) : res;
    }

    @Override
    public Optional<Map<String, Object>> getJob(String jobId) {
        try {
            // {id} 템플릿 변수로 넘겨야 id 안의 '#'이 %23으로 인코딩된다. 문자열로 붙이면 '#' 뒤가 잘린다.
            return Optional.ofNullable(client.get().uri("/jobs/{id}", jobId).retrieve().body(MAP));
        } catch (HttpClientErrorException.NotFound e) {
            // 없는 공고는 AI 장애가 아니라 요청한 대상이 없는 것이라 502로 바꾸지 않는다.
            return Optional.empty();
        } catch (RestClientException e) {
            throw toBusinessException(e);
        }
    }

    @Override
    public AiTailoredResume tailorResume(Map<String, Object> job, AiProfile profile, String resumeText) {
        AiTailoredResume res = call(() -> client.post()
                .uri("/ai/resume")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("job", job, "profile", profile, "resumeText", resumeText))
                .retrieve()
                .body(AiTailoredResume.class));
        if (res == null) {
            throw new BusinessException(ErrorCode.AI_SERVER_ERROR, "AI 서버가 빈 응답을 보냈습니다.");
        }
        return res;
    }

    @Override
    public AiPortfolioReview reviewPortfolio(String portfolioText, String portfolioUrl, Map<String, Object> job) {
        Map<String, Object> body = new HashMap<>();
        body.put("portfolioText", portfolioText == null ? "" : portfolioText);
        body.put("portfolioUrl", portfolioUrl == null ? "" : portfolioUrl);
        if (job != null) {
            body.put("job", job);
        }
        AiPortfolioReview res = callWithUserInput(() -> client.post()
                .uri("/ai/portfolio")
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(AiPortfolioReview.class));
        if (res == null || res.scores() == null) {
            throw new BusinessException(ErrorCode.AI_SERVER_ERROR, "AI 서버가 빈 응답을 보냈습니다.");
        }
        return res;
    }

    @Override
    public AiCompanyReadiness companyReadiness(List<String> companies, AiProfile profile) {
        AiCompanyReadiness res = call(() -> client.post()
                .uri("/ai/companies")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("companies", companies, "profile", profile))
                .retrieve()
                .body(AiCompanyReadiness.class));
        return res == null ? new AiCompanyReadiness(List.of()) : res;
    }

    @Override
    public AiCompanyPlan companyPlan(String company, AiProfile profile, String resumeText, String portfolioText) {
        AiCompanyPlan res = callWithUserInput(() -> client.post()
                .uri("/ai/company")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of(
                        "company", company,
                        "profile", profile,
                        "resumeText", resumeText == null ? "" : resumeText,
                        "portfolioText", portfolioText == null ? "" : portfolioText))
                .retrieve()
                .body(AiCompanyPlan.class));
        if (res == null || res.plan() == null) {
            throw new BusinessException(ErrorCode.AI_SERVER_ERROR, "AI 서버가 빈 응답을 보냈습니다.");
        }
        return res;
    }

    @Override
    public AiExtractedText extractText(String filename, byte[] content) {
        MultiValueMap<String, Object> form = new LinkedMultiValueMap<>();
        form.add("file", new ByteArrayResource(content) {
            @Override
            public String getFilename() {
                return filename;
            }
        });
        AiExtractedText res = callWithUserInput(() -> client.post()
                .uri("/ai/extract-text")
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(form)
                .retrieve()
                .body(AiExtractedText.class));
        if (res == null) {
            throw new BusinessException(ErrorCode.AI_SERVER_ERROR, "AI 서버가 빈 응답을 보냈습니다.");
        }
        return res;
    }

    /**
     * 사용자 입력 때문에 AI가 400을 줄 수 있는 호출(읽을 수 없는 파일, 공고 없는 회사)용.
     * 400만 INVALID_REQUEST로 AI 안내 문구를 담아 바꾸고, 나머지 실패는 call과 같이 502로 바꾼다.
     */
    private <T> T callWithUserInput(java.util.function.Supplier<T> request) {
        try {
            return request.get();
        } catch (HttpClientErrorException.BadRequest e) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST, aiErrorMessage(e), e);
        } catch (RestClientException e) {
            throw toBusinessException(e);
        }
    }

    /** AI의 {"error": "..."}에서 문구만 꺼낸다. 모양이 다르면 일반 문구를 쓴다. */
    private static String aiErrorMessage(HttpClientErrorException e) {
        try {
            Map<?, ?> body = e.getResponseBodyAs(Map.class);
            Object error = body == null ? null : body.get("error");
            if (error != null && !error.toString().isBlank()) {
                return error.toString();
            }
        } catch (RuntimeException ignored) {
            // 본문이 JSON이 아니면 아래 일반 문구로 넘어간다.
        }
        return "AI 서버가 요청을 처리할 수 없습니다.";
    }

    /** AI 서버의 4xx/5xx와 연결 실패를 모두 AI_SERVER_ERROR(502)로 바꾼다. 응답 메시지는 AI 서버의 {"error": ...}를 그대로 쓴다. */
    private <T> T call(java.util.function.Supplier<T> request) {
        try {
            return request.get();
        } catch (RestClientException e) {
            throw toBusinessException(e);
        }
    }

    private static BusinessException toBusinessException(RestClientException e) {
        if (e instanceof RestClientResponseException res) {
            return new BusinessException(ErrorCode.AI_SERVER_ERROR,
                    "AI 서버 오류(" + res.getStatusCode().value() + "): " + res.getResponseBodyAsString(), e);
        }
        return new BusinessException(ErrorCode.AI_SERVER_ERROR, ErrorCode.AI_SERVER_ERROR.defaultMessage(), e);
    }
}
