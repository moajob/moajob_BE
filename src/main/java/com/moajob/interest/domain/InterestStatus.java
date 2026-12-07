package com.moajob.interest.domain;

/** 관심 공고의 지원 진행 상태. 잘못 누른 것을 되돌릴 수 있게 어느 상태로든 바꿀 수 있다. */
public enum InterestStatus {
    INTERESTED,
    PREPARING,
    APPLIED
}
