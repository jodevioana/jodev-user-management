package com.jodev.userservice.persistence;

import com.jodev.userservice.model.persistence.UserEntity;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface UserDao extends JpaRepository<UserEntity, UUID> {
    
    boolean existsByEmail(String email);

    Page<UserEntity> findByFirstNameEquals(String filterTerm, Pageable pageable);

    Page<UserEntity> findByLastNameEquals(String filterTerm, Pageable pageable);

    Page<UserEntity> findByNicknameEquals(String filterTerm, Pageable pageable);

    Page<UserEntity> findByEmailEquals(String filterTerm, Pageable pageable);

    Page<UserEntity> findByCountryEquals(String filterTerm, Pageable pageable);
} 