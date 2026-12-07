package com.moajob.user.domain;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 추천·이력서 수정에 쓰는 회원 프로필. 값 객체라 바꿀 때는 새로 만든다.
 * 목록은 앞뒤 공백을 지우고, 대소문자만 다른 중복("java", "Java")은 처음 것 하나만 남긴다.
 */
public record Profile(List<String> skills, int years, List<String> desiredRoles, List<String> locations) {

    public static final int MAX_YEARS = 50;
    public static final int MAX_ITEMS = 30;
    public static final int MAX_ITEM_LENGTH = 50;

    private static final Profile EMPTY = new Profile(List.of(), 0, List.of(), List.of());

    public Profile {
        if (years < 0 || years > MAX_YEARS) {
            throw new IllegalArgumentException("years must be 0.." + MAX_YEARS);
        }
        skills = normalize(skills, "skills");
        desiredRoles = normalize(desiredRoles, "desiredRoles");
        locations = normalize(locations, "locations");
    }

    public static Profile empty() {
        return EMPTY;
    }

    private static List<String> normalize(List<String> values, String name) {
        if (values == null) {
            return List.of();
        }
        Map<String, String> unique = new LinkedHashMap<>();
        for (String value : values) {
            if (value == null || value.isBlank()) {
                continue;
            }
            String trimmed = value.trim();
            if (trimmed.length() > MAX_ITEM_LENGTH) {
                throw new IllegalArgumentException(name + " item too long: " + trimmed.length());
            }
            unique.putIfAbsent(trimmed.toLowerCase(Locale.ROOT), trimmed);
        }
        if (unique.size() > MAX_ITEMS) {
            throw new IllegalArgumentException(name + " has more than " + MAX_ITEMS + " items");
        }
        return List.copyOf(new ArrayList<>(unique.values()));
    }
}
