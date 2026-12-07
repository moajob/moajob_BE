package com.moajob.user.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.moajob.ai.application.port.out.AiProfile;
import com.moajob.global.error.BusinessException;
import com.moajob.global.error.ErrorCode;
import com.moajob.user.application.port.in.GetMyInfoUseCase.MyInfo;
import com.moajob.user.application.port.in.LogInUseCase.LogInCommand;
import com.moajob.user.application.port.in.LogInUseCase.LogInResult;
import com.moajob.user.application.port.in.SignUpUseCase.SignUpCommand;
import com.moajob.user.application.port.in.SignUpUseCase.SignUpResult;
import com.moajob.user.application.port.out.AccessTokenPort;
import com.moajob.user.application.port.out.PasswordHashPort;
import com.moajob.user.application.port.out.UserRepositoryPort;
import com.moajob.user.domain.Profile;
import com.moajob.user.domain.User;
import java.util.List;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** 스프링·DB 없이 포트 자리에 가짜 구현(페이크)을 꽂아 비즈니스 규칙만 검증한다. */
class UserServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-07T00:00:00Z");

    private FakeUserRepository repository;
    private UserService service;

    @BeforeEach
    void setUp() {
        repository = new FakeUserRepository();
        PasswordHashPort fakeHash = new PasswordHashPort() {
            @Override
            public String hash(String raw) {
                return "hashed:" + raw;
            }

            @Override
            public boolean matches(String raw, String hash) {
                return hash.equals("hashed:" + raw);
            }
        };
        AccessTokenPort fakeToken = (userId, issuedAt) ->
                new AccessTokenPort.IssuedToken("token-for-" + userId, issuedAt.plus(Duration.ofDays(7)));
        // 희망 기업은 company 도메인에서 오므로 고정 값으로 대신한다.
        service = new UserService(repository, fakeHash, fakeToken, userId -> List.of("당근", "토스"),
                Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void sign_up_stores_hashed_password_and_returns_id() {
        SignUpResult result = service.signUp(new SignUpCommand("환희", "password1!"));

        assertThat(result.userId()).isEqualTo(1L);
        assertThat(result.nickname()).isEqualTo("환희");
        User stored = repository.findByNickname("환희").orElseThrow();
        assertThat(stored.passwordHash()).isEqualTo("hashed:password1!");
        assertThat(stored.createdAt()).isEqualTo(NOW);
    }

    @Test
    void duplicate_nickname_is_rejected() {
        service.signUp(new SignUpCommand("환희", "password1!"));

        assertThatThrownBy(() -> service.signUp(new SignUpCommand("환희", "other-pass1")))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.errorCode()).isEqualTo(ErrorCode.DUPLICATE_NICKNAME));
    }

    @Test
    void log_in_issues_token_for_the_user_with_7_day_expiry() {
        Long id = service.signUp(new SignUpCommand("환희", "password1!")).userId();

        LogInResult result = service.logIn(new LogInCommand("환희", "password1!"));

        assertThat(result.accessToken()).isEqualTo("token-for-" + id);
        assertThat(result.expiresAt()).isEqualTo(NOW.plus(Duration.ofDays(7)));
    }

    @Test
    void wrong_password_and_unknown_nickname_give_the_same_error() {
        service.signUp(new SignUpCommand("환희", "password1!"));

        assertThatThrownBy(() -> service.logIn(new LogInCommand("환희", "wrong-pass1")))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.errorCode()).isEqualTo(ErrorCode.INVALID_CREDENTIALS));
        assertThatThrownBy(() -> service.logIn(new LogInCommand("없는사람", "password1!")))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.errorCode()).isEqualTo(ErrorCode.INVALID_CREDENTIALS));
    }

    @Test
    void my_info_returns_nickname_and_missing_user_is_not_found() {
        Long id = service.signUp(new SignUpCommand("환희", "password1!")).userId();

        assertThat(service.getMyInfo(id)).isEqualTo(new MyInfo(id, "환희"));
        assertThatThrownBy(() -> service.getMyInfo(999L))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.errorCode()).isEqualTo(ErrorCode.NOT_FOUND));
    }

    @Test
    void ai_profile_of_new_member_has_nickname_empty_profile_and_wish_companies() {
        Long id = service.signUp(new SignUpCommand("환희", "password1!")).userId();

        AiProfile profile = service.getAiProfile(id);

        assertThat(profile.name()).isEqualTo("환희");
        assertThat(profile.skills()).isEmpty();
        assertThat(profile.years()).isZero();
        assertThat(profile.wishCompanies()).containsExactly("당근", "토스");
    }

    @Test
    void updated_profile_is_returned_and_sent_to_ai() {
        Long id = service.signUp(new SignUpCommand("환희", "password1!")).userId();
        Profile profile = new Profile(List.of("Java", "Spring"), 2, List.of("백엔드"), List.of("서울"));

        assertThat(service.updateMyProfile(id, profile)).isEqualTo(profile);

        assertThat(service.getMyProfile(id)).isEqualTo(profile);
        AiProfile ai = service.getAiProfile(id);
        assertThat(ai.skills()).containsExactly("Java", "Spring");
        assertThat(ai.years()).isEqualTo(2);
        assertThat(ai.desiredRoles()).containsExactly("백엔드");
        assertThat(ai.locations()).containsExactly("서울");
        assertThat(ai.wishCompanies()).containsExactly("당근", "토스");
    }

    private static class FakeUserRepository implements UserRepositoryPort {

        private final Map<Long, User> store = new HashMap<>();
        private long sequence = 0;

        @Override
        public boolean existsByNickname(String nickname) {
            return findByNickname(nickname).isPresent();
        }

        @Override
        public Optional<User> findByNickname(String nickname) {
            return store.values().stream().filter(u -> u.nickname().equals(nickname)).findFirst();
        }

        @Override
        public Optional<User> findById(Long id) {
            return Optional.ofNullable(store.get(id));
        }

        @Override
        public User save(User user) {
            if (user.id() != null) {
                store.put(user.id(), user);
                return user;
            }
            User saved = User.restore(++sequence, user.nickname(), user.passwordHash(), user.createdAt(), user.profile());
            store.put(saved.id(), saved);
            return saved;
        }
    }
}
