package com.moajob.resume.adapter.out.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import com.moajob.resume.domain.MyResume;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.context.annotation.Import;

@DataJpaTest
@Import(MyResumePersistenceAdapter.class)
class MyResumePersistenceAdapterTest {

    private static final Instant NOW = Instant.parse("2026-12-07T00:00:00Z");

    @Autowired
    MyResumePersistenceAdapter adapter;

    @Autowired
    MyResumeJpaRepository jpaRepository;

    @Autowired
    TestEntityManager em;

    @Test
    void saving_twice_for_same_user_replaces_one_row() {
        adapter.save(new MyResume(1L, "old.pdf", "옛 이력서", false, NOW.minusSeconds(60)));
        adapter.save(new MyResume(1L, "new.pdf", "가".repeat(30_000), true, NOW));
        em.flush();
        em.clear();

        MyResume loaded = adapter.findByUserId(1L).orElseThrow();
        assertThat(loaded.filename()).isEqualTo("new.pdf");
        assertThat(loaded.text()).hasSize(30_000);
        assertThat(loaded.truncated()).isTrue();
        assertThat(jpaRepository.count()).isEqualTo(1);
    }

    @Test
    void delete_removes_only_my_resume_and_missing_is_fine() {
        adapter.save(new MyResume(1L, "a.pdf", "내 것", false, NOW));
        adapter.save(new MyResume(2L, "b.pdf", "남의 것", false, NOW));

        adapter.deleteByUserId(1L);
        adapter.deleteByUserId(1L);
        em.flush();

        assertThat(adapter.findByUserId(1L)).isEmpty();
        assertThat(adapter.findByUserId(2L)).isPresent();
    }
}
