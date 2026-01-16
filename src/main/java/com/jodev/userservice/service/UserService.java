package com.jodev.userservice.service;

import static com.jodev.userservice.model.api.UserResponse.fromUserEntity;

import com.jodev.userservice.exception.UnknownSortFieldException;
import com.jodev.userservice.exception.UserAlreadyExistsException;
import com.jodev.userservice.model.api.CreateUserRequest;
import com.jodev.userservice.model.api.UpdateUserRequest;
import com.jodev.userservice.model.api.UserResponse;
import com.jodev.userservice.model.persistence.Filter;
import com.jodev.userservice.model.persistence.UserEntity;
import com.jodev.userservice.persistence.UserDao;
import com.jodev.userservice.service.messaging.UserEventPublisher;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.cache.annotation.CacheConfig;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mapping.PropertyReferenceException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
@CacheConfig(cacheNames = {"userCache", "userListCache", "userFilterCache"})
public class UserService {

    private final UserDao userDao;
    private final PasswordEncoderService passwordEncoderService;
    private final UserEventPublisher userEventPublisher;

    @Cacheable(cacheNames = "userListCache",
        key = "{#pageable.pageNumber, #pageable.pageSize, #pageable.sort}")
    public Page<UserResponse> getAllUsers(Pageable pageable) {
        log.debug("Cache miss for getAllUsers with pageable: {}", pageable);
        try {
            return userDao.findAll(pageable)
                .map(UserResponse::fromUserEntity);
        } catch (PropertyReferenceException e) {
            throw new UnknownSortFieldException(
                "The sort field is unknown. " +
                    "Available sort options: firstName, lastName, email, " +
                    "nickname, country, createdAt, updatedAt.");
        }
    }

    @Cacheable(cacheNames = "userFilterCache",
        key = "{#filterTerm, #pageable.pageNumber, #pageable.pageSize, #pageable.sort}")
    public Page<UserResponse> filterUsers(String filterTerm, Pageable pageable) {
        var filter = Filter.fromQuery(filterTerm);

        log.debug("Cache miss for filterUsers with term: {} and pageable: {}", filterTerm, pageable);
        log.debug("Filtering users with {}: {}", filter.getKey(), filter.getValue());
        try {
            var searchResult = filter.getKey()
                .getSearchConsumer(filter.getValue(), pageable)
                .apply(userDao);

            return searchResult.map(UserResponse::fromUserEntity);
        } catch (PropertyReferenceException e) {
            throw new UnknownSortFieldException(
                "The sort field is unknown. " +
                    "Available sort options: firstName, lastName, email, " +
                    "nickname, country, createdAt, updatedAt.");
        }

    }

    public Optional<UserResponse> getUserById(UUID id) {
        return userDao.findById(id)
                .map(UserResponse::fromUserEntity);
    }

    public Optional<UserResponse> getUserByEmail(String email) {
        return userDao.findByEmailEquals(email, Pageable.unpaged())
            .stream()
            .findFirst()
            .map(UserResponse::fromUserEntity);
    }

    @CacheEvict(cacheNames = {"userListCache", "userFilterCache"}, allEntries = true)
    public UserResponse createUser(CreateUserRequest user) {
        if (userDao.existsByEmail(user.getEmail())) {
            throw new UserAlreadyExistsException("User with email " + user.getEmail() + " already exists");
        }

        var userEntity = UserEntity.builder()
            .firstName(user.getFirstName())
            .lastName(user.getLastName())
            .nickname(user.getNickname())
            .email(user.getEmail())
            .password(passwordEncoderService.encodePassword(user.getPassword()))
            .country(user.getCountry())
            .build();
        UserEntity savedUser = userDao.save(userEntity);

        UserResponse response = fromUserEntity(savedUser);
        userEventPublisher.publishUserCreatedEvent(response);
        
        log.debug("User created in the database with ID: {}", savedUser.getId());
        return response;
    }

    @CacheEvict(cacheNames = {"userListCache", "userFilterCache"},
        allEntries = true,
        condition = "!#result.isEmpty()")
    public Optional<UserResponse> updateUser(UUID id, UpdateUserRequest updatedUser) {
        return userDao
            .findById(id)
            .map(
                existingUser -> {
                    if (!existingUser.getEmail().equals(updatedUser.getEmail())
                        && userDao.existsByEmail(updatedUser.getEmail())) {
                        throw new UserAlreadyExistsException(
                            "User with email " + updatedUser.getEmail() + " already exists");
                    }

                    boolean updated = userWasUpdated(existingUser, updatedUser);
                    var response = updated
                        ? fromUserEntity(userDao.save(existingUser))
                        : fromUserEntity(existingUser);

                    if (updated) {
                        userEventPublisher.publishUserUpdatedEvent(response);
                        log.debug("User updated with ID: {}", response.getId());
                    } else {
                        log.debug("User with ID {} not modified; skipping update event", response.getId());
                    }
                    return response;
                });
    }

    @CacheEvict(cacheNames = {"userListCache", "userFilterCache"}, allEntries = true)
    public boolean deleteUser(UUID id) {
        return userDao.findById(id).map(userEntity -> {
            userDao.deleteById(id);

            userEventPublisher.publishUserDeletedEvent(fromUserEntity(userEntity));

            log.debug("User deleted with ID: {}", id);
            return true;
        }).orElse(false);
    }

    private boolean userWasUpdated(UserEntity existingUser, UpdateUserRequest userRequest) {
        boolean updated = Stream.of(
                new UserField(userRequest.getFirstName(), existingUser.getFirstName(), existingUser::setFirstName),
                new UserField(userRequest.getLastName(), existingUser.getLastName(), existingUser::setLastName),
                new UserField(userRequest.getNickname(), existingUser.getNickname(), existingUser::setNickname),
                new UserField(userRequest.getCountry(), existingUser.getCountry(), existingUser::setCountry),
                new UserField(userRequest.getEmail(), existingUser.getEmail(), existingUser::setEmail)
            )
            .map(UserField::updateIfNecessary)
            .reduce(false, Boolean::logicalOr);

        if (StringUtils.isNotBlank(userRequest.getPassword())) {
            if (!passwordEncoderService.matches(userRequest.getPassword(), existingUser.getPassword())) {
                existingUser.setPassword(passwordEncoderService.encodePassword(userRequest.getPassword()));
                updated = true;
            }
        }

        if (updated) {
            existingUser.setUpdatedAt(Instant.now());
        }

        return updated;

    }

    private record UserField(String newValue, String currentValue, Consumer<String> setter) {
        public boolean updateIfNecessary() {
                if (StringUtils.isNotBlank(newValue) && !newValue.equals(currentValue)) {
                    setter.accept(newValue);
                    return true;
                }
                return false;
            }
    }

} 
