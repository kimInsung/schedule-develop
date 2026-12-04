package com.example.scheduledevelop.user.service;

import com.example.scheduledevelop.comment.repository.CommentRepository;
import com.example.scheduledevelop.common.config.PasswordEncoder;
import com.example.scheduledevelop.common.exception.BadRequestException;
import com.example.scheduledevelop.common.exception.ConflictException;
import com.example.scheduledevelop.common.exception.ForbiddenException;
import com.example.scheduledevelop.common.exception.NotFoundException;
import com.example.scheduledevelop.common.exception.UnauthorizedException;
import com.example.scheduledevelop.schedule.repository.ScheduleRepository;
import com.example.scheduledevelop.user.dto.LoginRequestDto;
import com.example.scheduledevelop.user.dto.LoginResponseDto;
import com.example.scheduledevelop.user.dto.UserResponseDto;
import com.example.scheduledevelop.user.dto.UserSignupRequestDto;
import com.example.scheduledevelop.user.dto.UserUpdateRequestDto;
import com.example.scheduledevelop.user.entity.User;
import com.example.scheduledevelop.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Business logic and manual input validation for user management and session authentication.
 */
@Service
@RequiredArgsConstructor
public class UserService {

    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    private static final int MIN_PASSWORD_LENGTH = 8;
    private static final int MAX_FIELD_LENGTH = 255;

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final ScheduleRepository scheduleRepository;
    private final CommentRepository commentRepository;

    /**
     * Registers a new user after validation, duplicate email verification, and BCrypt password hashing.
     */
    @Transactional
    public UserResponseDto signup(UserSignupRequestDto request) {
        if (request == null) {
            throw new BadRequestException("요청 본문이 비어 있습니다.");
        }

        validateUsername(request.getUsername(), "유저명은 필수 입력값입니다.");
        validateEmail(request.getEmail(), "이메일은 필수 입력값입니다.");
        validateSignupPassword(request.getPassword());

        String normalizedEmail = normalizeEmail(request.getEmail());
        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new ConflictException("이미 사용 중인 이메일입니다.");
        }

        String encodedPassword = passwordEncoder.encode(request.getPassword());
        User user = new User(request.getUsername(), normalizedEmail, encodedPassword);
        User savedUser = userRepository.save(user);
        return UserResponseDto.from(savedUser);
    }

    /**
     * Authenticates a user by email and BCrypt password verification, returning safe user details for session storage.
     */
    @Transactional(readOnly = true)
    public LoginResponseDto login(LoginRequestDto request) {
        if (request == null) {
            throw new BadRequestException("요청 본문이 비어 있습니다.");
        }

        validateEmail(request.getEmail(), "이메일은 필수 입력값입니다.");
        if (request.getPassword() == null || request.getPassword().isBlank()) {
            throw new BadRequestException("비밀번호는 필수 입력값입니다.");
        }

        String normalizedEmail = normalizeEmail(request.getEmail());
        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new UnauthorizedException("이메일 또는 비밀번호가 일치하지 않습니다."));

        // Verify password hash without revealing whether email or password failed.
        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new UnauthorizedException("이메일 또는 비밀번호가 일치하지 않습니다.");
        }

        return LoginResponseDto.from(user);
    }

    @Transactional(readOnly = true)
    public List<UserResponseDto> findAllUsers() {
        return userRepository.findAll().stream()
                .map(UserResponseDto::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public UserResponseDto findUserById(Long userId) {
        User user = findUserOrThrow(userId);
        return UserResponseDto.from(user);
    }

    /**
     * Partially updates a user's profile after verifying authentication, existence, ownership,
     * manual input constraints, and email uniqueness.
     */
    @Transactional
    public UserResponseDto updateUser(Long userId, Long loginUserId, UserUpdateRequestDto request) {
        validateAuthenticated(loginUserId);
        User user = findUserOrThrow(userId);
        validateOwnership(user, loginUserId, "본인의 계정만 수정할 수 있습니다.");

        if (request == null || (request.getUsername() == null && request.getEmail() == null)) {
            throw new BadRequestException("수정할 항목을 최소 하나 이상 입력해야 합니다.");
        }

        if (request.getUsername() != null) {
            validateUsername(request.getUsername(), "유저명은 공백일 수 없습니다.");
        }

        String normalizedEmail = null;
        if (request.getEmail() != null) {
            validateEmail(request.getEmail(), "이메일은 공백일 수 없습니다.");
            normalizedEmail = normalizeEmail(request.getEmail());
            String currentEmail = normalizeEmail(user.getEmail());
            if (!Objects.equals(currentEmail, normalizedEmail) && userRepository.existsByEmail(normalizedEmail)) {
                throw new ConflictException("이미 사용 중인 이메일입니다.");
            }
        }

        user.updateProfile(request.getUsername(), normalizedEmail);
        // Flush changes immediately so @LastModifiedDate reflects the updated timestamp in the DTO.
        userRepository.flush();
        return UserResponseDto.from(user);
    }

    /**
     * Deletes a user account (and the comments/schedules that reference it) after verifying
     * authentication, existence, and ownership.
     */
    @Transactional
    public void deleteUser(Long userId, Long loginUserId) {
        validateAuthenticated(loginUserId);
        User user = findUserOrThrow(userId);
        validateOwnership(user, loginUserId, "본인의 계정만 삭제할 수 있습니다.");

        // FK-safe order (children before parents): comments written by the user, comments on the user's
        // schedules, the user's schedules, and finally the user row itself.
        commentRepository.deleteAllByUserId(userId);
        commentRepository.deleteAllByScheduleUserId(userId);
        scheduleRepository.deleteAllByUserId(userId);
        userRepository.delete(user);
    }

    private User findUserOrThrow(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("해당 유저를 찾을 수 없습니다."));
    }

    private void validateAuthenticated(Long loginUserId) {
        if (loginUserId == null) {
            throw new UnauthorizedException("로그인이 필요합니다.");
        }
    }

    private void validateOwnership(User targetUser, Long loginUserId, String message) {
        if (!Objects.equals(targetUser.getId(), loginUserId)) {
            throw new ForbiddenException(message);
        }
    }

    private void validateUsername(String username, String blankMessage) {
        if (username == null || username.isBlank()) {
            throw new BadRequestException(blankMessage);
        }
        if (username.length() > MAX_FIELD_LENGTH) {
            throw new BadRequestException("유저명은 255자 이하여야 합니다.");
        }
    }

    private void validateEmail(String email, String blankMessage) {
        if (email == null || email.isBlank()) {
            throw new BadRequestException(blankMessage);
        }
        if (email.length() > MAX_FIELD_LENGTH || !EMAIL_PATTERN.matcher(email).matches()) {
            throw new BadRequestException("올바른 이메일 형식이 아닙니다.");
        }
    }

    /**
     * Normalizes validated email addresses to lowercase using Locale.ROOT for consistent storage and lookup.
     */
    private String normalizeEmail(String email) {
        return email == null ? null : email.toLowerCase(Locale.ROOT);
    }

    private void validateSignupPassword(String password) {
        if (password == null || password.isBlank()) {
            throw new BadRequestException("비밀번호는 필수 입력값입니다.");
        }
        if (password.length() < MIN_PASSWORD_LENGTH) {
            throw new BadRequestException("비밀번호는 최소 8자 이상이어야 합니다.");
        }
        if (password.length() > MAX_FIELD_LENGTH) {
            throw new BadRequestException("비밀번호는 255자 이하여야 합니다.");
        }
    }
}
