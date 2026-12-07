package com.moajob.portfolio.application.service;

import com.moajob.ai.application.port.out.AiExtractedText;
import com.moajob.ai.application.port.out.AiServerPort;
import com.moajob.global.error.BusinessException;
import com.moajob.global.error.ErrorCode;
import com.moajob.portfolio.application.port.in.FindMyPortfolioTextUseCase;
import com.moajob.portfolio.application.port.in.MyPortfolioUseCase;
import com.moajob.portfolio.application.port.out.MyPortfolioRepositoryPort;
import com.moajob.portfolio.domain.MyPortfolio;
import java.time.Clock;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MyPortfolioService implements MyPortfolioUseCase, FindMyPortfolioTextUseCase {

    private final AiServerPort aiServerPort;
    private final MyPortfolioRepositoryPort repository;
    private final Clock clock;

    public MyPortfolioService(AiServerPort aiServerPort, MyPortfolioRepositoryPort repository, Clock clock) {
        this.aiServerPort = aiServerPort;
        this.repository = repository;
        this.clock = clock;
    }

    // 글 뽑기(AI 호출) 동안 DB 연결을 잡지 않도록 트랜잭션은 저장(어댑터) 쪽에만 둔다.
    @Override
    public MyPortfolio upload(Long userId, String filename, byte[] content) {
        if (content == null || content.length == 0) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST, "빈 파일입니다.");
        }
        // AI는 확장자로 형식을 고르므로 원래 파일명을 그대로 넘긴다.
        AiExtractedText extracted = aiServerPort.extractText(filename == null ? "" : filename, content);
        if (extracted.text().isBlank()) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST, "파일에서 글을 찾지 못했습니다.");
        }
        return repository.save(
                new MyPortfolio(userId, filename, extracted.text(), extracted.truncated(), clock.instant()));
    }

    @Override
    @Transactional(readOnly = true)
    public MyPortfolio get(Long userId) {
        return repository.findByUserId(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "올린 포트폴리오가 없습니다."));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<String> findMyPortfolioText(Long userId) {
        return repository.findByUserId(userId).map(MyPortfolio::text);
    }

    @Override
    @Transactional
    public void delete(Long userId) {
        repository.deleteByUserId(userId);
    }
}
