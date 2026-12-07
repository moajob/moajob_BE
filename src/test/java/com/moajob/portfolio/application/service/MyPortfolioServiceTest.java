package com.moajob.portfolio.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.moajob.ai.application.port.out.AiExtractedText;
import com.moajob.ai.application.port.out.AiServerPort;
import com.moajob.global.error.BusinessException;
import com.moajob.global.error.ErrorCode;
import com.moajob.portfolio.application.port.out.MyPortfolioRepositoryPort;
import com.moajob.portfolio.domain.MyPortfolio;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class MyPortfolioServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-07T00:00:00Z");
    private static final byte[] FILE = {1, 2, 3};

    private final AiServerPort ai = mock(AiServerPort.class);
    private final Map<Long, MyPortfolio> store = new HashMap<>();
    private final MyPortfolioService service = new MyPortfolioService(ai, new MyPortfolioRepositoryPort() {
        @Override
        public Optional<MyPortfolio> findByUserId(Long userId) {
            return Optional.ofNullable(store.get(userId));
        }

        @Override
        public MyPortfolio save(MyPortfolio p) {
            store.put(p.userId(), p);
            return p;
        }

        @Override
        public void deleteByUserId(Long userId) {
            store.remove(userId);
        }
    }, Clock.fixed(NOW, ZoneOffset.UTC));

    @Test
    void upload_replaces_and_text_is_available_to_other_domains() {
        given(ai.extractText("a.pdf", FILE)).willReturn(new AiExtractedText("a.pdf", "pdf", "옛 글", 3, false));
        given(ai.extractText("b.md", FILE)).willReturn(new AiExtractedText("b.md", "md", "새 글", 3, false));

        service.upload(1L, "a.pdf", FILE);
        service.upload(1L, "b.md", FILE);

        assertThat(service.get(1L).filename()).isEqualTo("b.md");
        assertThat(service.findMyPortfolioText(1L)).contains("새 글");
        assertThat(service.findMyPortfolioText(2L)).isEmpty();
    }

    @Test
    void empty_file_never_reaches_ai_and_missing_portfolio_is_404() {
        assertThatThrownBy(() -> service.upload(1L, "a.pdf", new byte[0]))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.errorCode()).isEqualTo(ErrorCode.INVALID_REQUEST));
        verify(ai, never()).extractText(any(), any());
        assertThatThrownBy(() -> service.get(1L))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.errorCode()).isEqualTo(ErrorCode.NOT_FOUND));
    }
}
