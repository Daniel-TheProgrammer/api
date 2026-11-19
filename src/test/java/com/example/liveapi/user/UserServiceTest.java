package com.example.liveapi.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.liveapi.user.dto.UserRequest;
import com.example.liveapi.user.dto.UserResponse;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    private UserService userService;

    @BeforeEach
    void setUp() {
        userService = new UserService(userRepository, new UserMapper());
    }

    @Test
    void createPersistsAndReturnsResponse() {
        UserRequest request = new UserRequest("Jane", "jane@example.com");
        when(userRepository.findByEmailIgnoreCase("jane@example.com")).thenReturn(Optional.empty());
        when(userRepository.saveAndFlush(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(7L);
            return u;
        });

        UserResponse response = userService.create(request);

        assertThat(response.id()).isEqualTo(7L);
        assertThat(response.email()).isEqualTo("jane@example.com");
    }

    @Test
    void createRejectsDuplicateEmail() {
        User existing = user(1L, "Other", "jane@example.com");
        when(userRepository.findByEmailIgnoreCase("jane@example.com")).thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> userService.create(new UserRequest("Jane", "jane@example.com")))
                .isInstanceOf(EmailAlreadyUsedException.class);
        verify(userRepository, never()).saveAndFlush(any());
    }

    @Test
    void updateAllowsKeepingOwnEmail() {
        User existing = user(1L, "Jane", "jane@example.com");
        when(userRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(userRepository.findByEmailIgnoreCase("jane@example.com")).thenReturn(Optional.of(existing));
        when(userRepository.saveAndFlush(existing)).thenReturn(existing);

        UserResponse response = userService.update(1L, new UserRequest("Jane Doe", "jane@example.com"));

        assertThat(response.name()).isEqualTo("Jane Doe");
    }

    @Test
    void updateRejectsEmailOwnedByAnotherUser() {
        User target = user(1L, "Jane", "jane@example.com");
        User other = user(2L, "Other", "other@example.com");
        when(userRepository.findById(1L)).thenReturn(Optional.of(target));
        when(userRepository.findByEmailIgnoreCase("other@example.com")).thenReturn(Optional.of(other));

        assertThatThrownBy(() -> userService.update(1L, new UserRequest("Jane", "other@example.com")))
                .isInstanceOf(EmailAlreadyUsedException.class);
    }

    @Test
    void deleteUnknownUserThrowsNotFound() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.delete(99L))
                .isInstanceOf(UserNotFoundException.class)
                .hasMessageContaining("99");
    }

    private static User user(Long id, String name, String email) {
        User u = new User();
        u.setId(id);
        u.setName(name);
        u.setEmail(email);
        return u;
    }
}
