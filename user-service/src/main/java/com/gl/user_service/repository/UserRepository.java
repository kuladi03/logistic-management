package com.gl.user_service.repository;

import com.gl.user_service.entity.Role;
import com.gl.user_service.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface UserRepository extends MongoRepository<User, UUID> {
    Page<User> findByRoleAndIsDeleted(Role role, boolean isDeleted, Pageable pageable);
    Page<User> findByIsDeleted(boolean isDeleted, Pageable pageable);

    boolean existsByEmail(String email);

    Optional<User> findByEmail(String email);
}
