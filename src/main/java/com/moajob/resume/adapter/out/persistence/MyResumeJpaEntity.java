package com.moajob.resume.adapter.out.persistence;

import com.moajob.resume.domain.MyResume;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/** 회원당 한 행이라 user_id를 그대로 기본 키로 쓴다. 같은 회원이 두 번 들어갈 수 없다. */
@Entity
@Table(name = "my_resumes")
class MyResumeJpaEntity {

    // AI가 30,000자까지 잘라 주지만 한글 등 여러 바이트 문자를 생각해 넉넉히 둔다.
    private static final int TEXT_LENGTH = 100_000;

    @Id
    @Column(name = "user_id")
    private Long userId;

    @Column(name = "filename", nullable = false, length = MyResume.MAX_FILENAME_LENGTH)
    private String filename;

    @Column(name = "text", nullable = false, length = TEXT_LENGTH)
    private String text;

    @Column(name = "truncated", nullable = false)
    private boolean truncated;

    @Column(name = "uploaded_at", nullable = false)
    private Instant uploadedAt;

    protected MyResumeJpaEntity() {
    }

    static MyResumeJpaEntity from(MyResume resume) {
        MyResumeJpaEntity e = new MyResumeJpaEntity();
        e.userId = resume.userId();
        e.replaceWith(resume);
        return e;
    }

    void replaceWith(MyResume resume) {
        this.filename = resume.filename();
        this.text = resume.text();
        this.truncated = resume.truncated();
        this.uploadedAt = resume.uploadedAt();
    }

    MyResume toDomain() {
        return new MyResume(userId, filename, text, truncated, uploadedAt);
    }
}
