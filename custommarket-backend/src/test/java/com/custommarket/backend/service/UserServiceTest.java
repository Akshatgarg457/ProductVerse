package com.custommarket.backend.service;

import com.custommarket.backend.dto.ChangePasswordRequest;
import com.custommarket.backend.dto.UpdateUserRequest;
import com.custommarket.backend.dto.UserResponse;
import com.custommarket.backend.model.Role;
import com.custommarket.backend.model.User;
import com.custommarket.backend.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UserService userService;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void getsCurrentAuthenticatedUserWithoutExposingPassword() {
        authenticateAs("profileuser");
        User user = user();
        when(userRepository.findByUsername("profileuser")).thenReturn(Optional.of(user));

        UserResponse response = userService.getCurrentUser();

        assertEquals(user.getId(), response.getId());
        assertEquals(user.getEmail(), response.getEmail());
        assertFalse(Arrays.stream(UserResponse.class.getDeclaredFields())
                .anyMatch(field -> field.getName().equalsIgnoreCase("password")));
    }

    @Test
    void updatesProfileForCurrentUser() {
        authenticateAs("profileuser");
        User user = user();
        UpdateUserRequest request = new UpdateUserRequest("Updated Name", "updateduser", "https://example.com/image.jpg");
        when(userRepository.findByUsername("profileuser")).thenReturn(Optional.of(user));
        when(userRepository.existsByUsername("updateduser")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        UserResponse response = userService.updateProfile(request);

        assertEquals("Updated Name", response.getName());
        assertEquals("updateduser", response.getUsername());
        assertEquals("https://example.com/image.jpg", response.getProfileImage());
    }

    @Test
    void rejectsDuplicateUsernameDuringProfileUpdate() {
        authenticateAs("profileuser");
        UpdateUserRequest request = new UpdateUserRequest("Updated Name", "takenuser", null);
        when(userRepository.findByUsername("profileuser")).thenReturn(Optional.of(user()));
        when(userRepository.existsByUsername("takenuser")).thenReturn(true);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> userService.updateProfile(request)
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void changesPasswordUsingEncodedValue() {
        authenticateAs("profileuser");
        User user = user();
        ChangePasswordRequest request = new ChangePasswordRequest("old-password", "new-password123");
        when(userRepository.findByUsername("profileuser")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("old-password", "encoded-old-password")).thenReturn(true);
        when(passwordEncoder.encode("new-password123")).thenReturn("encoded-new-password");

        userService.changePassword(request);

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());
        assertEquals("encoded-new-password", userCaptor.getValue().getPassword());
        assertFalse("new-password123".equals(userCaptor.getValue().getPassword()));
    }

    @Test
    void rejectsIncorrectCurrentPassword() {
        authenticateAs("profileuser");
        ChangePasswordRequest request = new ChangePasswordRequest("incorrect-password", "new-password123");
        when(userRepository.findByUsername("profileuser")).thenReturn(Optional.of(user()));
        when(passwordEncoder.matches("incorrect-password", "encoded-old-password")).thenReturn(false);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> userService.changePassword(request)
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void getUsersReturnsUsersWithoutSensitiveFields() {
        when(userRepository.findAll(any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(user())));

        Page<UserResponse> page = userService.getUsers(PageRequest.of(0, 10));

        assertEquals(1, page.getContent().size());
        assertEquals("profileuser", page.getContent().get(0).getUsername());
        assertEquals(Role.USER, page.getContent().get(0).getRole());
        assertFalse(Arrays.stream(UserResponse.class.getDeclaredFields())
                .anyMatch(field -> field.getName().equalsIgnoreCase("password")));
    }

    @Test
    void getUsersPassesPageRequestToRepository() {
        when(userRepository.findAll(any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of()));

        userService.getUsers(PageRequest.of(1, 5));

        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        verify(userRepository).findAll(pageableCaptor.capture());
        assertEquals(1, pageableCaptor.getValue().getPageNumber());
        assertEquals(5, pageableCaptor.getValue().getPageSize());
    }

    private void authenticateAs(String username) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(username, null, List.of())
        );
    }

    private User user() {
        User user = new User();
        user.setId(1L);
        user.setName("Profile User");
        user.setEmail("profile@example.com");
        user.setUsername("profileuser");
        user.setPassword("encoded-old-password");
        user.setRole(Role.USER);
        return user;
    }
}
