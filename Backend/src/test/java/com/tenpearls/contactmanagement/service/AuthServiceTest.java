package com.tenpearls.contactmanagement.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import com.tenpearls.contactmanagement.dto.AuthResponse;
import com.tenpearls.contactmanagement.dto.ChangePasswordRequest;
import com.tenpearls.contactmanagement.dto.LoginRequest;
import com.tenpearls.contactmanagement.dto.RegisterRequest;
import com.tenpearls.contactmanagement.dto.UserResponse;
import com.tenpearls.contactmanagement.entity.User;
import com.tenpearls.contactmanagement.exception.DuplicateResourceException;
import com.tenpearls.contactmanagement.exception.InvalidCredentialsException;
import com.tenpearls.contactmanagement.exception.InvalidRequestException;
import com.tenpearls.contactmanagement.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    private static final String PASSWORD = "Passw0rdTest";
    private static final String PHONE = "+923001234567";
    // 40 x "é" is 40 characters but 80 UTF-8 bytes, above BCrypt's 72-byte limit
    private static final String OVER_LIMIT_PASSWORD = "\u00e9".repeat(40);
    private static final AuthResponse TOKEN_RESPONSE = new AuthResponse("token", "Bearer", 3600);

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @InjectMocks
    private AuthService authService;

    // ---------- register ----------

    @Test
    void register_withEmail_normalizesEmailHashesPasswordAndReturnsToken() {
        RegisterRequest request = new RegisterRequest("Alice@Example.com", null, PASSWORD);
        when(userRepository.existsByEmail("alice@example.com")).thenReturn(false);
        when(passwordEncoder.encode(PASSWORD)).thenReturn("hashed");
        when(userRepository.saveAndFlush(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(jwtService.buildAuthResponse(any(User.class))).thenReturn(TOKEN_RESPONSE);

        AuthResponse response = authService.register(request);

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(userRepository).saveAndFlush(saved.capture());
        assertThat(saved.getValue().getEmail()).isEqualTo("alice@example.com");
        assertThat(saved.getValue().getPhone()).isNull();
        assertThat(saved.getValue().getPasswordHash()).isEqualTo("hashed");
        assertThat(response).isEqualTo(TOKEN_RESPONSE);
        verify(userRepository, never()).existsByPhone(any());
    }

    @Test
    void register_withPhoneOnly_savesUserWithoutEmail() {
        RegisterRequest request = new RegisterRequest(null, PHONE, PASSWORD);
        when(userRepository.existsByPhone(PHONE)).thenReturn(false);
        when(passwordEncoder.encode(PASSWORD)).thenReturn("hashed");
        when(userRepository.saveAndFlush(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(jwtService.buildAuthResponse(any(User.class))).thenReturn(TOKEN_RESPONSE);

        authService.register(request);

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(userRepository).saveAndFlush(saved.capture());
        assertThat(saved.getValue().getEmail()).isNull();
        assertThat(saved.getValue().getPhone()).isEqualTo(PHONE);
        verify(userRepository, never()).existsByEmail(any());
    }

    @Test
    void register_withoutEmailOrPhone_throwsInvalidRequest() {
        RegisterRequest request = new RegisterRequest("   ", "", PASSWORD);

        assertThatThrownBy(() -> authService.register(request))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessageContaining("email or a phone");

        verifyNoInteractions(userRepository, passwordEncoder);
    }

    @Test
    void register_duplicateEmail_throwsDuplicateResource() {
        RegisterRequest request = new RegisterRequest("alice@example.com", null, PASSWORD);
        when(userRepository.existsByEmail("alice@example.com")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(request))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("email");

        verify(userRepository, never()).saveAndFlush(any());
        verify(passwordEncoder, never()).encode(any());
    }

    @Test
    void register_duplicatePhone_throwsDuplicateResource() {
        RegisterRequest request = new RegisterRequest(null, PHONE, PASSWORD);
        when(userRepository.existsByPhone(PHONE)).thenReturn(true);

        assertThatThrownBy(() -> authService.register(request))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("phone");

        verify(userRepository, never()).saveAndFlush(any());
    }

    @Test
    void register_passwordOverBcryptByteLimit_throwsInvalidRequest() {
        RegisterRequest request = new RegisterRequest("alice@example.com", null, OVER_LIMIT_PASSWORD);

        assertThatThrownBy(() -> authService.register(request))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessageContaining("72 bytes");

        verifyNoInteractions(userRepository, passwordEncoder);
    }

    @Test
    void register_concurrentDuplicate_isReportedAsDuplicateResource() {
        RegisterRequest request = new RegisterRequest("alice@example.com", null, PASSWORD);
        when(userRepository.existsByEmail("alice@example.com")).thenReturn(false);
        when(passwordEncoder.encode(PASSWORD)).thenReturn("hashed");
        when(userRepository.saveAndFlush(any(User.class)))
                .thenThrow(new DataIntegrityViolationException("unique constraint"));

        assertThatThrownBy(() -> authService.register(request))
                .isInstanceOf(DuplicateResourceException.class);
    }

    // ---------- login ----------

    @Test
    void login_withEmail_isCaseInsensitiveAndReturnsToken() {
        User user = userWithHash("alice@example.com", null, "hash");
        when(userRepository.findByEmail("alice@example.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches(PASSWORD, "hash")).thenReturn(true);
        when(jwtService.buildAuthResponse(user)).thenReturn(TOKEN_RESPONSE);

        AuthResponse response = authService.login(new LoginRequest(" Alice@Example.com ", PASSWORD));

        assertThat(response).isEqualTo(TOKEN_RESPONSE);
    }

    @Test
    void login_withPhone_looksUpByPhone() {
        User user = userWithHash(null, PHONE, "hash");
        when(userRepository.findByPhone(PHONE)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches(PASSWORD, "hash")).thenReturn(true);
        when(jwtService.buildAuthResponse(user)).thenReturn(TOKEN_RESPONSE);

        AuthResponse response = authService.login(new LoginRequest(PHONE, PASSWORD));

        assertThat(response).isEqualTo(TOKEN_RESPONSE);
        verify(userRepository, never()).findByEmail(any());
    }

    @Test
    void login_wrongPassword_throwsInvalidCredentials() {
        User user = userWithHash("alice@example.com", null, "hash");
        when(userRepository.findByEmail("alice@example.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("WrongPassword1", "hash")).thenReturn(false);

        assertThatThrownBy(() -> authService.login(new LoginRequest("alice@example.com", "WrongPassword1")))
                .isInstanceOf(InvalidCredentialsException.class);

        verifyNoInteractions(jwtService);
    }

    @Test
    void login_unknownUser_throwsSameGenericError() {
        when(userRepository.findByEmail("nobody@example.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.login(new LoginRequest("nobody@example.com", PASSWORD)))
                .isInstanceOf(InvalidCredentialsException.class)
                .hasMessage("Invalid email/phone or password");

        verifyNoInteractions(passwordEncoder, jwtService);
    }

    @Test
    void login_passwordOverBcryptByteLimit_isRejectedWithoutQueryingTheDatabase() {
        assertThatThrownBy(() -> authService.login(new LoginRequest("alice@example.com", OVER_LIMIT_PASSWORD)))
                .isInstanceOf(InvalidCredentialsException.class);

        verifyNoInteractions(userRepository, passwordEncoder);
    }

    // ---------- change password ----------

    @Test
    void changePassword_success_storesNewHash() {
        User user = userWithHash("alice@example.com", null, "old-hash");
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("OldPassw0rd", "old-hash")).thenReturn(true);
        when(passwordEncoder.matches("NewPassw0rd123", "old-hash")).thenReturn(false);
        when(passwordEncoder.encode("NewPassw0rd123")).thenReturn("new-hash");

        authService.changePassword(1L, new ChangePasswordRequest("OldPassw0rd", "NewPassw0rd123"));

        assertThat(user.getPasswordHash()).isEqualTo("new-hash");
        verify(userRepository).save(user);
    }

    @Test
    void changePassword_wrongCurrentPassword_throwsInvalidRequest() {
        User user = userWithHash("alice@example.com", null, "old-hash");
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("WrongOld1", "old-hash")).thenReturn(false);

        assertThatThrownBy(() -> authService.changePassword(1L,
                new ChangePasswordRequest("WrongOld1", "NewPassw0rd123")))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessage("Current password is incorrect");

        verify(passwordEncoder, never()).encode(any());
        verify(userRepository, never()).save(any());
    }

    @Test
    void changePassword_sameAsCurrent_throwsInvalidRequest() {
        User user = userWithHash("alice@example.com", null, "old-hash");
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("OldPassw0rd", "old-hash")).thenReturn(true);
        when(passwordEncoder.matches("SamePassw0rd", "old-hash")).thenReturn(true);

        assertThatThrownBy(() -> authService.changePassword(1L,
                new ChangePasswordRequest("OldPassw0rd", "SamePassw0rd")))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessageContaining("different");

        verify(passwordEncoder, never()).encode(any());
    }

    @Test
    void changePassword_newPasswordOverBcryptByteLimit_throwsInvalidRequest() {
        User user = userWithHash("alice@example.com", null, "old-hash");
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("OldPassw0rd", "old-hash")).thenReturn(true);

        assertThatThrownBy(() -> authService.changePassword(1L,
                new ChangePasswordRequest("OldPassw0rd", OVER_LIMIT_PASSWORD)))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessageContaining("72 bytes");

        verify(passwordEncoder, never()).encode(any());
    }

    @Test
    void changePassword_userNoLongerExists_throwsInvalidCredentials() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.changePassword(99L,
                new ChangePasswordRequest("OldPassw0rd", "NewPassw0rd123")))
                .isInstanceOf(InvalidCredentialsException.class);
    }

    // ---------- current user ----------

    @Test
    void getCurrentUser_returnsUserDetailsWithoutPasswordHash() {
        User user = userWithHash("alice@example.com", PHONE, "hash");
        ReflectionTestUtils.setField(user, "id", 7L);
        when(userRepository.findById(7L)).thenReturn(Optional.of(user));

        UserResponse response = authService.getCurrentUser(7L);

        assertThat(response.id()).isEqualTo(7L);
        assertThat(response.email()).isEqualTo("alice@example.com");
        assertThat(response.phone()).isEqualTo(PHONE);
    }

    private User userWithHash(String email, String phone, String hash) {
        User user = new User(email, phone, hash);
        ReflectionTestUtils.setField(user, "id", 1L);
        return user;
    }
}