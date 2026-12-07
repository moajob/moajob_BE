package com.moajob.notification.domain;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * 회원의 마감 알림 설정. 메일 주소는 알림에만 쓰려고 회원 정보와 따로 둔다.
 *
 * @param daysBefore 마감 며칠 전에 알릴지(D-n). 0이면 마감 당일. 큰 수부터 정렬해 둔다
 */
public record NotificationSetting(Long userId, String email, boolean enabled, List<Integer> daysBefore) {

    public static final int MAX_DAYS_BEFORE = 14;
    public static final int MAX_DAY_OPTIONS = 5;
    public static final int MAX_EMAIL_LENGTH = 254;
    public static final List<Integer> DEFAULT_DAYS_BEFORE = List.of(3, 1);

    // 형식만 대략 본다. 실제로 받는 주소인지는 메일이 가 봐야 안다.
    private static final Pattern EMAIL = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");

    public NotificationSetting {
        Objects.requireNonNull(userId, "userId");
        email = email == null || email.isBlank() ? null : email.strip();
        if (email != null && (email.length() > MAX_EMAIL_LENGTH || !EMAIL.matcher(email).matches())) {
            throw new IllegalArgumentException("invalid email");
        }
        if (enabled && email == null) {
            throw new IllegalArgumentException("email is required to enable notifications");
        }
        daysBefore = normalizeDays(daysBefore);
    }

    /** 설정한 적이 없는 회원의 기본값. 알림은 꺼져 있다(메일 주소가 없으므로). */
    public static NotificationSetting defaultFor(Long userId) {
        return new NotificationSetting(userId, null, false, DEFAULT_DAYS_BEFORE);
    }

    /** 오늘 기준 마감까지 남은 날이 설정한 D-n 중 하나면 그 n, 아니면 -1. 날짜는 모두 한국 날짜다. */
    public int dueDaysBefore(LocalDate deadline, LocalDate today) {
        if (deadline == null) {
            return -1; // 상시 채용
        }
        int left = (int) ChronoUnit.DAYS.between(today, deadline);
        return daysBefore.contains(left) ? left : -1;
    }

    /** 후보를 조회할 범위의 끝: 오늘 + 가장 큰 n. */
    public LocalDate lookAheadUntil(LocalDate today) {
        return today.plusDays(daysBefore.get(0));
    }

    private static List<Integer> normalizeDays(List<Integer> raw) {
        if (raw == null || raw.isEmpty()) {
            return DEFAULT_DAYS_BEFORE;
        }
        List<Integer> days = raw.stream().filter(Objects::nonNull).distinct()
                .sorted((a, b) -> b - a).toList();
        if (days.isEmpty() || days.size() > MAX_DAY_OPTIONS
                || days.get(0) > MAX_DAYS_BEFORE || days.get(days.size() - 1) < 0) {
            throw new IllegalArgumentException("daysBefore must be 1.." + MAX_DAY_OPTIONS + " values in 0.."
                    + MAX_DAYS_BEFORE);
        }
        return days;
    }
}
