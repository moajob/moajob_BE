package com.moajob.user.application.service;

import com.moajob.ai.application.port.out.AiProfile;
import com.moajob.company.application.port.in.GetWishCompaniesUseCase;
import com.moajob.global.error.BusinessException;
import com.moajob.global.error.ErrorCode;
import com.moajob.user.application.port.in.GetAiProfileUseCase;
import com.moajob.user.application.port.in.GetMyInfoUseCase;
import com.moajob.user.application.port.in.LogInUseCase;
import com.moajob.user.application.port.in.MyProfileUseCase;
import com.moajob.user.application.port.in.SignUpUseCase;
import com.moajob.user.application.port.out.AccessTokenPort;
import com.moajob.user.application.port.out.AccessTokenPort.IssuedToken;
import com.moajob.user.application.port.out.PasswordHashPort;
import com.moajob.user.application.port.out.UserRepositoryPort;
import com.moajob.user.domain.Profile;
import com.moajob.user.domain.User;
import java.time.Clock;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService
        implements SignUpUseCase, LogInUseCase, GetMyInfoUseCase, GetAiProfileUseCase, MyProfileUseCase {

    private final UserRepositoryPort userRepositoryPort;
    private final PasswordHashPort passwordHashPort;
    private final AccessTokenPort accessTokenPort;
    private final GetWishCompaniesUseCase getWishCompaniesUseCase;
    private final Clock clock;

    public UserService(UserRepositoryPort userRepositoryPort, PasswordHashPort passwordHashPort,
                       AccessTokenPort accessTokenPort, GetWishCompaniesUseCase getWishCompaniesUseCase,
                       Clock clock) {
        this.getWishCompaniesUseCase = getWishCompaniesUseCase;
        this.userRepositoryPort = userRepositoryPort;
        this.passwordHashPort = passwordHashPort;
        this.accessTokenPort = accessTokenPort;
        this.clock = clock;
    }

    @Override
    @Transactional
    public SignUpResult signUp(SignUpCommand command) {
        // 미리 확인해 대부분의 중복을 친절한 메시지로 막는다. 동시 가입 경쟁은 DB 유니크 제약이 최종으로 막는다.
        if (userRepositoryPort.existsByNickname(command.nickname())) {
            throw new BusinessException(ErrorCode.DUPLICATE_NICKNAME);
        }
        User user = User.create(command.nickname(), passwordHashPort.hash(command.rawPassword()), clock.instant());
        User saved = userRepositoryPort.save(user);
        return new SignUpResult(saved.id(), saved.nickname());
    }

    @Override
    @Transactional(readOnly = true)
    public LogInResult logIn(LogInCommand command) {
        // 닉네임이 없는 경우와 비밀번호가 틀린 경우를 같은 오류로 내린다. 어느 쪽이 틀렸는지 알려 주면
        // 비밀번호 대입 공격이 "있는 닉네임"만 골라 시도할 수 있다.
        User user = userRepositoryPort.findByNickname(command.nickname())
                .filter(u -> passwordHashPort.matches(command.rawPassword(), u.passwordHash()))
                .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_CREDENTIALS));
        IssuedToken token = accessTokenPort.issue(user.id(), clock.instant());
        return new LogInResult(token.value(), token.expiresAt());
    }

    @Override
    @Transactional(readOnly = true)
    public MyInfo getMyInfo(Long userId) {
        User user = findUser(userId);
        return new MyInfo(user.id(), user.nickname());
    }

    @Override
    @Transactional(readOnly = true)
    public AiProfile getAiProfile(Long userId) {
        return AiProfileMapper.toAiProfile(findUser(userId), getWishCompaniesUseCase.getWishCompanies(userId));
    }

    @Override
    @Transactional(readOnly = true)
    public Profile getMyProfile(Long userId) {
        return findUser(userId).profile();
    }

    @Override
    @Transactional
    public Profile updateMyProfile(Long userId, Profile profile) {
        User user = findUser(userId);
        user.changeProfile(profile);
        return userRepositoryPort.save(user).profile();
    }

    private User findUser(Long userId) {
        // 토큰은 유효하지만 그 사이 회원이 사라진 경우. 토큰이 만료될 때까지 생길 수 있다.
        return userRepositoryPort.findById(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "회원을 찾을 수 없습니다."));
    }
}
