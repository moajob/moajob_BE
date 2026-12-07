package com.moajob.resume.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

interface MyResumeJpaRepository extends JpaRepository<MyResumeJpaEntity, Long> {
}
