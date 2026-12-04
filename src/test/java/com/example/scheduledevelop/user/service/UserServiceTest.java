package com.example.scheduledevelop.user.service;

import com.example.scheduledevelop.comment.repository.CommentRepository;
import com.example.scheduledevelop.common.config.PasswordEncoder;
import com.example.scheduledevelop.common.exception.BadRequestException;
import com.example.scheduledevelop.common.exception.UnauthorizedException;
import com.example.scheduledevelop.schedule.repository.ScheduleRepository;
import com.example.scheduledevelop.user.dto.LoginRequestDto;
import com.example.scheduledevelop.user.dto.LoginResponseDto;
import com.example.scheduledevelop.user.dto.UserResponseDto;
import com.example.scheduledevelop.user.dto.UserSignupRequestDto;
import com.example.scheduledevelop.user.dto.UserUpdateRequestDto;
import com.example.scheduledevelop.user.entity.User;
import com.example.scheduledevelop.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests verifying Lv 6 BCrypt encoding/matching and Lv 5 PATCH service checks in UserService.
 */
@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private ScheduleRepository scheduleRepository;

    @Mock
    private CommentRepository commentRepository;

    private PasswordEncoder passwordEncoder;
    private UserService userService;

    @BeforeEach
    void setUp() {
        passwordEncoder = new PasswordEncoder();
        userService = new UserService(userRepository, passwordEncoder, scheduleRepository, commentRepository);
    }

    @Test
    void signupEncodesPasswordWithBcryptBeforeSaving() {
        UserSignupRequestDto request = new UserSignupRequestDto("김인성", "Insung@Example.com", "password1234");
        when(userRepository.existsByEmail("insung@example.com")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            User saved = invocation.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", 1L);
            return saved;
        });

        UserResponseDto response = userService.signup(request);

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());
        User capturedUser = userCaptor.getValue();

        assertEquals("insung@example.com", capturedUser.getEmail());
        assertNotEquals("password1234", capturedUser.getPassword());
        assertTrue(passwordEncoder.matches("password1234", capturedUser.getPassword()));
        assertEquals(1L, response.getId());
    }

    @Test
    void loginVerifiesBcryptHashAndRejectsWrongPassword() {
        String encoded = passwordEncoder.encode("password1234");
        User user = new User("김인성", "insung@example.com", encoded);
        ReflectionTestUtils.setField(user, "id", 1L);
        when(userRepository.findByEmail("insung@example.com")).thenReturn(Optional.of(user));

        LoginResponseDto response = userService.login(new LoginRequestDto("Insung@Example.com", "password1234"));
        assertEquals(1L, response.getId());
        assertEquals("김인성", response.getUsername());

        assertThrows(UnauthorizedException.class,
                () -> userService.login(new LoginRequestDto("insung@example.com", "wrong123")));
    }

    @Test
    void updateUserAllowsPartialUpdateAndRejectsBlankOrEmptyPatch() {
        User user = new User("김인성", "insung@example.com", passwordEncoder.encode("password1234"));
        ReflectionTestUtils.setField(user, "id", 1L);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        UserResponseDto updated = userService.updateUser(1L, 1L, new UserUpdateRequestDto("김인성_수정", null));
        assertEquals("김인성_수정", updated.getUsername());
        assertEquals("insung@example.com", updated.getEmail());

        assertThrows(BadRequestException.class,
                () -> userService.updateUser(1L, 1L, new UserUpdateRequestDto(null, null)));
        assertThrows(BadRequestException.class,
                () -> userService.updateUser(1L, 1L, new UserUpdateRequestDto("   ", null)));
    }
}
