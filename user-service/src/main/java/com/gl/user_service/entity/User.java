package com.gl.user_service.entity;

import lombok.*;
import org.springframework.boot.autoconfigure.web.WebProperties;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.UUID;

@Document(collection="users")
@Data
public class User {
    @Id
    @Indexed
    private UUID id;

    private String fullName;
    private String email;
    private String phone;
    private String password;
    private Role role;
    private boolean active;
    private boolean isDeleted;

    private Instant createdAt;
    private Instant updatedAt;
}
