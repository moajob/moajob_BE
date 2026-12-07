package com.moajob.company.domain;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * 회원의 희망 기업 이름 목록. 적은 순서가 우선순위다.
 * 최대 개수는 AI 준비도 API가 한 번에 받는 회사 수(10)에 맞췄다. 한 번 호출로 모든 카드를 그릴 수 있게 하려는 것이다.
 */
public record WishCompanies(List<String> names) {

    public static final int MAX_COMPANIES = 10;
    public static final int MAX_NAME_LENGTH = 50;

    public WishCompanies {
        names = normalize(names);
    }

    public static WishCompanies empty() {
        return new WishCompanies(List.of());
    }

    public boolean isEmpty() {
        return names.isEmpty();
    }

    /** 앞뒤 공백을 지우고, 빈 이름과 대소문자만 다른 중복(처음 것만 남김)을 뺀다. */
    private static List<String> normalize(List<String> raw) {
        if (raw == null) {
            return List.of();
        }
        List<String> result = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (String name : raw) {
            String cleaned = normalizeName(name);
            if (cleaned.isEmpty()) {
                continue;
            }
            if (cleaned.length() > MAX_NAME_LENGTH) {
                throw new IllegalArgumentException("company name must be at most " + MAX_NAME_LENGTH + " chars");
            }
            if (seen.add(cleaned.toLowerCase(Locale.ROOT))) {
                result.add(cleaned);
            }
        }
        if (result.size() > MAX_COMPANIES) {
            throw new IllegalArgumentException("at most " + MAX_COMPANIES + " companies");
        }
        return List.copyOf(result);
    }

    /** 회사 이름 하나를 정리한다. 준비 계획 요청의 회사 이름에도 같은 규칙을 쓴다. */
    public static String normalizeName(String name) {
        return name == null ? "" : name.strip();
    }
}
