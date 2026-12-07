package com.moajob.portfolio.adapter.in.web;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.moajob.global.error.BusinessException;
import com.moajob.global.error.ErrorCode;
import com.moajob.global.security.JwtConfig;
import com.moajob.global.security.SecurityConfig;
import com.moajob.portfolio.application.port.in.MyPortfolioUseCase;
import com.moajob.portfolio.application.port.in.PortfolioReviewUseCase;
import com.moajob.portfolio.application.port.in.PortfolioReviewUseCase.ReviewCommand;
import com.moajob.portfolio.application.port.in.PortfolioReviewUseCase.ReviewPage;
import com.moajob.portfolio.domain.MyPortfolio;
import com.moajob.portfolio.domain.PortfolioReview;
import com.moajob.portfolio.domain.PortfolioReview.Score;
import com.moajob.portfolio.domain.PortfolioReview.Scores;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest({MyPortfolioController.class, PortfolioReviewController.class})
@Import({SecurityConfig.class, JwtConfig.class})
class PortfolioControllerTest {

    private static final Instant NOW = Instant.parse("2026-12-07T00:00:00Z");
    private static final PortfolioReview REVIEW = new PortfolioReview(5L, 7L, null, null, null, "me/app",
            new Scores(new Score(4, "설명 근거"), new Score(3, "b"), new Score(2, "c"), new Score(4, "d")),
            List.of("강점"), List.of("개선점"), List.of(new PortfolioReview.Suggestion("README", "실행 방법 추가")), NOW);

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    MyPortfolioUseCase myPortfolioUseCase;

    @MockitoBean
    PortfolioReviewUseCase reviewUseCase;

    @Test
    void upload_my_portfolio() throws Exception {
        given(myPortfolioUseCase.upload(eq(7L), eq("포트폴리오.pdf"), any()))
                .willReturn(new MyPortfolio(7L, "포트폴리오.pdf", "글", false, NOW));

        mockMvc.perform(multipart(HttpMethod.PUT, "/api/portfolios/me")
                        .file(new MockMultipartFile("file", "포트폴리오.pdf", "application/pdf", new byte[]{1}))
                        .with(jwt().jwt(j -> j.subject("7"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.filename").value("포트폴리오.pdf"))
                .andExpect(jsonPath("$.chars").value(1));
    }

    @Test
    void review_returns_201_with_camel_case_scores_and_average() throws Exception {
        given(reviewUseCase.review(7L, new ReviewCommand(null, "https://github.com/me/app", null))).willReturn(REVIEW);

        mockMvc.perform(post("/api/portfolios/reviews").with(jwt().jwt(j -> j.subject("7")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"portfolioUrl\":\"https://github.com/me/app\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.scores.projectDescription.score").value(4))
                .andExpect(jsonPath("$.scores.problemSolving.evidence").value("c"))
                .andExpect(jsonPath("$.averageScore").value(3.3))
                .andExpect(jsonPath("$.source").value("me/app"))
                .andExpect(jsonPath("$.suggestions[0].target").value("README"))
                .andExpect(jsonPath("$.userId").doesNotExist());
    }

    @Test
    void non_github_url_is_400_before_ai() throws Exception {
        for (String url : new String[]{"https://notion.so/x", "javascript:alert(1)", "https://github.com.evil.example/x"}) {
            mockMvc.perform(post("/api/portfolios/reviews").with(jwt().jwt(j -> j.subject("7")))
                            .contentType(MediaType.APPLICATION_JSON).content("{\"portfolioUrl\":\"" + url + "\"}"))
                    .andExpect(status().isBadRequest());
        }
        verify(reviewUseCase, never()).review(anyLong(), any());
    }

    @Test
    void unreadable_repo_message_passes_through() throws Exception {
        given(reviewUseCase.review(eq(7L), any()))
                .willThrow(new BusinessException(ErrorCode.INVALID_REQUEST, "me/private 저장소나 README를 찾지 못했습니다."));

        mockMvc.perform(post("/api/portfolios/reviews").with(jwt().jwt(j -> j.subject("7")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"portfolioUrl\":\"https://github.com/me/private\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("me/private 저장소나 README를 찾지 못했습니다."));
    }

    @Test
    void list_hides_evidence_and_suggestions() throws Exception {
        given(reviewUseCase.list(7L, 0, 20)).willReturn(new ReviewPage(List.of(REVIEW), 0, 20, 1));

        mockMvc.perform(get("/api/portfolios/reviews").with(jwt().jwt(j -> j.subject("7"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].averageScore").value(3.3))
                .andExpect(jsonPath("$.items[0].scores").doesNotExist())
                .andExpect(jsonPath("$.items[0].suggestions").doesNotExist());
        mockMvc.perform(get("/api/portfolios/reviews")).andExpect(status().isUnauthorized());
    }
}
