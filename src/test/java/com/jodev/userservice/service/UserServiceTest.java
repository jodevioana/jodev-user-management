package com.jodev.userservice.service;

import static org.mockito.Mockito.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

import com.jodev.userservice.model.api.CreateUserRequest;
import com.jodev.userservice.model.api.UpdateUserRequest;
import com.jodev.userservice.model.api.UserResponse;
import com.jodev.userservice.exception.UnknownFilterException;
import com.jodev.userservice.exception.UserAlreadyExistsException;
import com.jodev.userservice.service.messaging.UserEventPublisher;
import com.jodev.userservice.persistence.UserDao;
import com.jodev.userservice.model.persistence.UserEntity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserDao userDao;

    @Mock
    private PasswordEncoderService passwordEncoderService;

    @Mock
    private UserEventPublisher userEventPublisher;

    private UserService userService;

    private static final UUID USER_ID = UUID.randomUUID();
    private static final String EMAIL = "test@example.com";
    private static final String PASSWORD = "pass123123123";
    private static final String ENCODED_PASSWORD = "encodedPass123123123";
    private static final String FIRST_NAME = "John";
    private static final String LAST_NAME = "Doe";
    private static final String NICKNAME = "johndoe";
    private static final String COUNTRY = "RO";

    @BeforeEach
    void setUp() {
        userService = new UserService(userDao, passwordEncoderService, userEventPublisher);
    }

    @Test
    void getAllUsers_ShouldReturnPageOfUsers() {
        Pageable pageable = PageRequest.of(0, 10);
        UserEntity userEntity = createUserEntity();
        Page<UserEntity> userPage = new PageImpl<>(List.of(userEntity));
        when(userDao.findAll(pageable)).thenReturn(userPage);

        Page<UserResponse> result = userService.getAllUsers(pageable);

        assertThat(result).isNotEmpty();
        assertThat(result.getContent().getFirst().getId()).isEqualTo(USER_ID);
        verify(userDao).findAll(pageable);
    }

    @Test
    void getUserById_WhenUserExists_ShouldReturnUser() {
        UserEntity userEntity = createUserEntity();
        when(userDao.findById(USER_ID)).thenReturn(Optional.of(userEntity));

        Optional<UserResponse> result = userService.getUserById(USER_ID);

        assertThat(result).isPresent();
        assertThat(result.get().getId()).isEqualTo(USER_ID);
        verify(userDao).findById(USER_ID);
    }

    @Test
    void getUserById_WhenUserDoesNotExist_ShouldReturnEmpty() {
        when(userDao.findById(USER_ID)).thenReturn(Optional.empty());

        Optional<UserResponse> result = userService.getUserById(USER_ID);

        assertThat(result).isEmpty();
        verify(userDao).findById(USER_ID);
    }

    @Test
    void createUser_WhenEmailNotTaken_ShouldCreateUser() {
        CreateUserRequest request = createUserRequest();
        UserEntity userEntity = createUserEntity();
        when(userDao.existsByEmail(EMAIL)).thenReturn(false);
        when(passwordEncoderService.encodePassword(PASSWORD)).thenReturn(ENCODED_PASSWORD);
        when(userDao.save(any(UserEntity.class))).thenReturn(userEntity);

        UserResponse result = userService.createUser(request);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(USER_ID);
        verify(userEventPublisher).publishUserCreatedEvent(any(UserResponse.class));
    }

    @Test
    void createUser_WhenEmailTaken_ShouldThrowException() {
        CreateUserRequest request = createUserRequest();
        when(userDao.existsByEmail(EMAIL)).thenReturn(true);

        assertThatThrownBy(() -> userService.createUser(request))
                .isInstanceOf(UserAlreadyExistsException.class)
                .hasMessageContaining(EMAIL);
    }

    @Test
    void updateUser_WhenUserExistsAndEmailNotTaken_ShouldUpdateUser() {
        UpdateUserRequest request = createUpdateRequest();
        UserEntity existingUser = createUserEntity();

        when(passwordEncoderService.encodePassword(any())).thenReturn("encodedPass");
        when(userDao.findById(USER_ID)).thenReturn(Optional.of(existingUser));
        when(userDao.save(any(UserEntity.class))).thenReturn(existingUser);

        Optional<UserResponse> result = userService.updateUser(USER_ID, request);

        assertThat(result).isPresent();
        verify(userEventPublisher).publishUserUpdatedEvent(any(UserResponse.class));
    }

    @Test
    void updateUser_WhenUserDoesNotExist_ShouldReturnEmpty() {
        UpdateUserRequest request = createUpdateRequest();
        when(userDao.findById(USER_ID)).thenReturn(Optional.empty());

        Optional<UserResponse> result = userService.updateUser(USER_ID, request);

        assertThat(result).isEmpty();
    }

    @Test
    void updateUser_WhenNoChanges_ShouldNotPersistOrPublishEvents() {
        UpdateUserRequest request = UpdateUserRequest.builder().build();
        UserEntity existingUser = createUserEntity();

        when(userDao.findById(USER_ID)).thenReturn(Optional.of(existingUser));

        Optional<UserResponse> result = userService.updateUser(USER_ID, request);

        assertThat(result).isPresent();
        verify(userDao, never()).save(any(UserEntity.class));
        verify(userEventPublisher, never()).publishUserUpdatedEvent(any(UserResponse.class));
    }

    @Test
    void updateUser_WhenPasswordUnchanged_ShouldNotRehashOrSave() {
        UpdateUserRequest request = UpdateUserRequest.builder()
            .password(PASSWORD)
            .build();
        UserEntity existingUser = createUserEntity();

        when(userDao.findById(USER_ID)).thenReturn(Optional.of(existingUser));
        when(passwordEncoderService.matches(PASSWORD, ENCODED_PASSWORD)).thenReturn(true);

        Optional<UserResponse> result = userService.updateUser(USER_ID, request);

        assertThat(result).isPresent();
        verify(passwordEncoderService).matches(PASSWORD, ENCODED_PASSWORD);
        verify(passwordEncoderService, never()).encodePassword(any());
        verify(userDao, never()).save(any(UserEntity.class));
        verify(userEventPublisher, never()).publishUserUpdatedEvent(any(UserResponse.class));
    }

    @Test
    void deleteUser_WhenUserExists_ShouldDeleteAndReturnTrue() {
        UserEntity userEntity = createUserEntity();
        when(userDao.findById(USER_ID)).thenReturn(Optional.of(userEntity));

        boolean result = userService.deleteUser(USER_ID);

        assertThat(result).isTrue();
        verify(userDao).deleteById(USER_ID);
        verify(userEventPublisher).publishUserDeletedEvent(any(UserResponse.class));
    }

    @Test
    void deleteUser_WhenUserDoesNotExist_ShouldReturnFalse() {
        when(userDao.findById(USER_ID)).thenReturn(Optional.empty());

        boolean result = userService.deleteUser(USER_ID);
        
        assertThat(result).isFalse();
        verify(userDao, never()).deleteById(any());
        verify(userEventPublisher, never()).publishUserDeletedEvent(any());
    }

    @Test
    void filterUsers_WithEmailFilter_ShouldReturnFilteredUsers() {
        Pageable pageable = PageRequest.of(0, 10);
        UserEntity userEntity = createUserEntity();
        Page<UserEntity> userPage = new PageImpl<>(List.of(userEntity));
        when(userDao.findByEmailEquals(EMAIL, pageable)).thenReturn(userPage);

        Page<UserResponse> result = userService.filterUsers("email:" + EMAIL, pageable);

        assertThat(result).isNotEmpty();
        assertThat(result.getContent().getFirst().getEmail()).isEqualTo(EMAIL);
        verify(userDao).findByEmailEquals(EMAIL, pageable);
    }

    @Test
    void filterUsers_WithInvalidFilter_ShouldThrowException() {
        Pageable pageable = PageRequest.of(0, 10);
        String invalidFilter = "invalid:filter";

        assertThatThrownBy(() -> userService.filterUsers(invalidFilter, pageable))
                .isInstanceOf(UnknownFilterException.class)
                .hasMessageContaining("The provided filter in the request is unknown.");
    }

    @Test
    void updateUser_WhenUpdatingEmail_AndEmailTaken_ShouldThrowException() {
        var newEmail = "newemail@example.com";
        UpdateUserRequest request = createUpdateRequest().toBuilder()
            .email(newEmail)
            .build();
        UserEntity existingUser = createUserEntity();
        
        when(userDao.findById(USER_ID)).thenReturn(Optional.of(existingUser));
        when(userDao.existsByEmail(newEmail)).thenReturn(true);

        assertThatThrownBy(() -> userService.updateUser(USER_ID, request))
                .isInstanceOf(UserAlreadyExistsException.class)
                .hasMessageContaining(newEmail);
    }

    @Test
    void updateUser_WithPartialUpdate_ShouldOnlyUpdateProvidedFields() {
        UpdateUserRequest request = UpdateUserRequest.builder()
                .firstName("NewFirstName")
                .build();
        UserEntity existingUser = createUserEntity();
        Instant originalUpdateTime = existingUser.getUpdatedAt();
        String originalEmail = existingUser.getEmail();
        String originalLastName = existingUser.getLastName();
        
        when(userDao.findById(USER_ID)).thenReturn(Optional.of(existingUser));
        when(userDao.save(any(UserEntity.class))).thenAnswer(i -> i.getArguments()[0]);

        Optional<UserResponse> result = userService.updateUser(USER_ID, request);

        assertThat(result).isPresent();
        UserResponse updatedUser = result.get();
        assertThat(updatedUser.getFirstName()).isEqualTo("NewFirstName");
        assertThat(updatedUser.getEmail()).isEqualTo(originalEmail);
        assertThat(updatedUser.getLastName()).isEqualTo(originalLastName);
        assertThat(existingUser.getUpdatedAt()).isAfter(originalUpdateTime);
    }

    @Test
    void updateUser_ShouldUpdateTimestamp() {
        UpdateUserRequest request = createUpdateRequest();
        UserEntity existingUser = createUserEntity();
        Instant originalUpdateTime = existingUser.getUpdatedAt();

        when(passwordEncoderService.encodePassword(any())).thenReturn("encodedPass");
        when(userDao.findById(USER_ID)).thenReturn(Optional.of(existingUser));
        when(userDao.save(any(UserEntity.class))).thenAnswer(i -> i.getArguments()[0]);

        Optional<UserResponse> result = userService.updateUser(USER_ID, request);

        assertThat(result).isPresent();
        assertThat(existingUser.getUpdatedAt())
            .isAfter(originalUpdateTime)
            .isCloseTo(Instant.now(), within(1, ChronoUnit.SECONDS));
    }

    @Test
    void getUserByEmail_WhenUserExists_ShouldReturnUser() {
        UserEntity userEntity = createUserEntity();
        Page<UserEntity> userPage = new PageImpl<>(List.of(userEntity));
        when(userDao.findByEmailEquals(EMAIL, Pageable.unpaged())).thenReturn(userPage);

        Optional<UserResponse> result = userService.getUserByEmail(EMAIL);

        assertThat(result).isPresent();
        assertThat(result.get().getEmail()).isEqualTo(EMAIL);
        verify(userDao).findByEmailEquals(EMAIL, Pageable.unpaged());
    }

    @Test
    void getUserByEmail_WhenUserDoesNotExist_ShouldReturnEmpty() {
        Page<UserEntity> emptyPage = new PageImpl<>(List.of());
        when(userDao.findByEmailEquals(EMAIL, Pageable.unpaged())).thenReturn(emptyPage);

        Optional<UserResponse> result = userService.getUserByEmail(EMAIL);

        assertThat(result).isEmpty();
        verify(userDao).findByEmailEquals(EMAIL, Pageable.unpaged());
    }

    private UserEntity createUserEntity() {
        return UserEntity.builder()
                .id(USER_ID)
                .email(EMAIL)
                .password(ENCODED_PASSWORD)
                .firstName(FIRST_NAME)
                .lastName(LAST_NAME)
                .nickname(NICKNAME)
                .country(COUNTRY)
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();
    }

    private CreateUserRequest createUserRequest() {
        return CreateUserRequest.builder()
                .email(EMAIL)
                .password(PASSWORD)
                .firstName(FIRST_NAME)
                .lastName(LAST_NAME)
                .nickname(NICKNAME)
                .country(COUNTRY)
                .build();
    }

    private UpdateUserRequest createUpdateRequest() {
        return UpdateUserRequest.builder()
                .email(EMAIL)
                .password(PASSWORD)
                .firstName(FIRST_NAME)
                .lastName(LAST_NAME)
                .nickname(NICKNAME)
                .country(COUNTRY)
                .build();
    }
}
