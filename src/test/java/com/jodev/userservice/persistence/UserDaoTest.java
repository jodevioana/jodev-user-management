package com.jodev.userservice.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import com.jodev.userservice.model.persistence.UserEntity;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.ActiveProfiles;

import java.time.Instant;
import java.util.List;

@DataJpaTest
@ActiveProfiles("test")
class UserDaoTest {

    private static final String EMAIL = "test-efg@example.com";
    private static final String PASSWORD = UUID.randomUUID().toString();
    private static final String FIRST_NAME = "TestFirst";
    private static final String LAST_NAME = "TestLast";
    private static final String NICKNAME = "TestNickname";
    private static final String COUNTRY = "RO";
    private static final Instant NOW = Instant.now();

    @Autowired
    private UserDao userDao;

    @AfterEach
    void cleanup() {
        userDao.deleteAll();
    }

    @Test
    void findByEmailEquals_ShouldReturnMatchingUsers() {
        // Given
        UserEntity user = createUser(EMAIL);
        userDao.save(user);

        // When
        Page<UserEntity> result = userDao.findByEmailEquals(EMAIL, PageRequest.of(0, 10));

        // Then
        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().getFirst().getEmail()).isEqualTo(EMAIL);
    }

    @Test
    void findByEmailEquals_WhenNoMatch_ShouldReturnEmptyPage() {
        // When
        Page<UserEntity> result = userDao.findByEmailEquals("nonexistent@example.com", PageRequest.of(0, 10));

        // Then
        assertThat(result.getContent()).isEmpty();
    }

    @Test
    void existsByEmail_WhenEmailExists_ShouldReturnTrue() {
        // Given
        UserEntity user = createUser(EMAIL);
        userDao.save(user);

        // When
        boolean exists = userDao.existsByEmail(EMAIL);

        // Then
        assertThat(exists).isTrue();
    }

    @Test
    void existsByEmail_WhenEmailDoesNotExist_ShouldReturnFalse() {
        // When
        boolean exists = userDao.existsByEmail("nonexistent@example.com");

        // Then
        assertThat(exists).isFalse();
    }

    @Test
    void findByCountryEquals_ShouldReturnUsersFromCountry() {
        // Given
        UserEntity user1 = createUser("user1@example.com", "US");
        UserEntity user2 = createUser("user2@example.com", "DE");
        UserEntity user3 = createUser("user3@example.com", "US");
        userDao.saveAll(List.of(user1, user2, user3));

        // When
        Page<UserEntity> result = userDao.findByCountryEquals("US", PageRequest.of(0, 10));

        // Then
        assertThat(result.getContent()).hasSize(2);
        assertThat(result.getContent()).extracting(UserEntity::getCountry)
                .containsOnly("US");
    }

    @Test
    void findAll_WithSorting_ShouldReturnSortedUsers() {
        // Given
        UserEntity user1 = createUser("user1@example.com");
        UserEntity user2 = createUser("user2@example.com");
        UserEntity user3 = createUser("user3@example.com");
        userDao.saveAll(List.of(user1, user2, user3));

        // When
        Page<UserEntity> result = userDao.findAll(
            PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "email")));

        // Then
        assertThat(result.getContent()).hasSize(3);
        assertThat(result.getContent()).extracting(UserEntity::getEmail)
                .containsExactly("user3@example.com", "user2@example.com", "user1@example.com");
    }

    @Test
    void findByNicknameEquals_ShouldReturnUserWithNickname() {
        // Given
        var nickname = "testuser";
        UserEntity user = createUser(EMAIL).toBuilder()
            .nickname(nickname)
            .build();
        userDao.save(user);

        // When
        Page<UserEntity> result = userDao.findByNicknameEquals(nickname, PageRequest.of(0, 10));

        // Then
        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().getFirst().getNickname()).isEqualTo(nickname);
    }

    @Test
    void findByFirstNameEquals_ShouldReturnUsersWithFirstName() {
        // Given
        UserEntity user1 = createUser("user1@example.com").toBuilder()
            .firstName(FIRST_NAME)
            .build();
        user1.setFirstName(FIRST_NAME);
        UserEntity user2 = createUser("user2@example.com");
        user2.setFirstName("Jane");
        UserEntity user3 = createUser("user3@example.com");
        user3.setFirstName(FIRST_NAME);
        userDao.saveAll(List.of(user1, user2, user3));

        // When
        Page<UserEntity> result = userDao.findByFirstNameEquals(FIRST_NAME, PageRequest.of(0, 10));

        // Then
        assertThat(result.getContent()).hasSize(2);
        assertThat(result.getContent()).extracting(UserEntity::getFirstName)
                .containsOnly(FIRST_NAME);
    }

    @Test
    void findByLastNameEquals_ShouldReturnUsersWithLastName() {
        // Given
        UserEntity user1 = createUser("user1@example.com");
        user1.setLastName(LAST_NAME);
        UserEntity user2 = createUser("user2@example.com");
        user2.setLastName("Smith");
        UserEntity user3 = createUser("user3@example.com");
        user3.setLastName(LAST_NAME);
        userDao.saveAll(List.of(user1, user2, user3));

        // When
        Page<UserEntity> result = userDao.findByLastNameEquals(LAST_NAME, PageRequest.of(0, 10));

        // Then
        assertThat(result.getContent()).hasSize(2);
        assertThat(result.getContent()).extracting(UserEntity::getLastName)
                .containsOnly(LAST_NAME);
    }

    @Test
    void save_ShouldGenerateIdAndTimestamps() {
        // Given
        UserEntity user = UserEntity.builder()
                .email(EMAIL)
                .password(PASSWORD)
                .firstName(FIRST_NAME)
                .lastName(LAST_NAME)
                .nickname(NICKNAME)
                .country(COUNTRY)
                .build();

        // When
        UserEntity savedUser = userDao.save(user);

        // Then
        assertThat(savedUser.getId()).isNotNull();
        assertThat(savedUser.getCreatedAt()).isNotNull();
        assertThat(savedUser.getUpdatedAt()).isNotNull();
    }

    private UserEntity createUser(String email) {
        return createUser(email, COUNTRY);
    }

    private UserEntity createUser(String email, String country) {
        return UserEntity.builder()
                .email(email)
                .password(PASSWORD)
                .firstName(FIRST_NAME)
                .lastName(LAST_NAME)
                .nickname(email.split("@")[0])
                .country(country)
                .createdAt(NOW.minusSeconds(10))
                .updatedAt(NOW)
                .build();
    }
}