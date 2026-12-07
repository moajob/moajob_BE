package com.moajob.resume.application.service;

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
import com.moajob.resume.application.port.out.MyResumeRepositoryPort;
import com.moajob.resume.domain.MyResume;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class MyResumeServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-07T00:00:00Z");
    private static final byte[] FILE = {1, 2, 3};

    private final AiServerPort ai = mock(AiServerPort.class);
    private final FakeRepository repository = new FakeRepository();
    private final MyResumeService service = new MyResumeService(ai, repository, Clock.fixed(NOW, ZoneOffset.UTC));

    @Test
    void upload_extracts_text_and_replaces_previous_resume() {
        given(ai.extractText("old.pdf", FILE)).willReturn(new AiExtractedText("old.pdf", "pdf", "옛 이력서", 5, false));
        given(ai.extractText("new.docx", FILE)).willReturn(new AiExtractedText("new.docx", "docx", "새 이력서", 5, true));

        service.upload(1L, "old.pdf", FILE);
        MyResume saved = service.upload(1L, "new.docx", FILE);

        assertThat(saved.text()).isEqualTo("새 이력서");
        assertThat(saved.truncated()).isTrue();
        assertThat(saved.uploadedAt()).isEqualTo(NOW);
        assertThat(service.get(1L).filename()).isEqualTo("new.docx");
    }

    @Test
    void empty_file_is_rejected_without_calling_ai() {
        assertThatThrownBy(() -> service.upload(1L, "a.pdf", new byte[0]))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.errorCode()).isEqualTo(ErrorCode.INVALID_REQUEST));
        verify(ai, never()).extractText(any(), any());
    }

    @Test
    void file_without_any_text_is_400() {
        given(ai.extractText("blank.pdf", FILE)).willReturn(new AiExtractedText("blank.pdf", "pdf", " ", 0, false));

        assertThatThrownBy(() -> service.upload(1L, "blank.pdf", FILE))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.errorCode()).isEqualTo(ErrorCode.INVALID_REQUEST));
    }

    @Test
    void get_without_upload_is_404_and_delete_is_idempotent() {
        assertThatThrownBy(() -> service.get(1L))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.errorCode()).isEqualTo(ErrorCode.NOT_FOUND));
        service.delete(1L);
    }

    private static class FakeRepository implements MyResumeRepositoryPort {

        private final Map<Long, MyResume> store = new HashMap<>();

        @Override
        public Optional<MyResume> findByUserId(Long userId) {
            return Optional.ofNullable(store.get(userId));
        }

        @Override
        public MyResume save(MyResume resume) {
            store.put(resume.userId(), resume);
            return resume;
        }

        @Override
        public void deleteByUserId(Long userId) {
            store.remove(userId);
        }
    }
}
