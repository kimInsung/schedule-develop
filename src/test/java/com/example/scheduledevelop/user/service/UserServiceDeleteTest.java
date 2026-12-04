package com.example.scheduledevelop.user.service;

import com.example.scheduledevelop.comment.repository.CommentRepository;
import com.example.scheduledevelop.common.config.PasswordEncoder;
import com.example.scheduledevelop.common.exception.ForbiddenException;
import com.example.scheduledevelop.common.exception.NotFoundException;
import com.example.scheduledevelop.common.exception.UnauthorizedException;
import com.example.scheduledevelop.schedule.repository.ScheduleRepository;
import com.example.scheduledevelop.user.entity.User;
import com.example.scheduledevelop.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Verifies the FK-safe deletion order of UserService.deleteUser and that guards run before any delete.
 */
@ExtendWith(MockitoExtension.class)
class UserServiceDeleteTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private ScheduleRepository scheduleRepository;

    @Mock
    private CommentRepository commentRepository;

    private UserService userService;
    private User user;

    @BeforeEach
    void setUp() {
        userService = new UserService(userRepository, new PasswordEncoder(), scheduleRepository, commentRepository);
        user = new User("김인성", "insung@example.com", "encoded");
        ReflectionTestUtils.setField(user, "id", 1L);
    }

    @Test
    void deleteUserRemovesChildrenBeforeUser() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        userService.deleteUser(1L, 1L);

        InOrder order = inOrder(commentRepository, scheduleRepository, userRepository);
        order.verify(commentRepository).deleteAllByUserId(1L);
        order.verify(commentRepository).deleteAllByScheduleUserId(1L);
        order.verify(scheduleRepository).deleteAllByUserId(1L);
        order.verify(userRepository).delete(user);
    }

    @Test
    void deleteUserKeepsAuthChecksAndDeletesNothingOnFailure() {
        assertThrows(UnauthorizedException.class, () -> userService.deleteUser(1L, null));

        when(userRepository.findById(404L)).thenReturn(Optional.empty());
        assertThrows(NotFoundException.class, () -> userService.deleteUser(404L, 1L));

        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        assertThrows(ForbiddenException.class, () -> userService.deleteUser(1L, 2L));

        verifyNoInteractions(commentRepository, scheduleRepository);
        verify(userRepository, org.mockito.Mockito.never()).delete(user);
        org.mockito.Mockito.verify(userRepository, org.mockito.Mockito.never()).deleteById(anyLong());
    }
}
