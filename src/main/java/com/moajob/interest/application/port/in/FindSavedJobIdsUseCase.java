package com.moajob.interest.application.port.in;

import java.util.Collection;
import java.util.Set;

/** 다른 도메인(추천 목록 등)이 "이 공고들 중 회원이 저장한 것"을 표시할 때 쓴다. */
public interface FindSavedJobIdsUseCase {

    Set<String> findSavedJobIds(Long userId, Collection<String> jobIds);
}
