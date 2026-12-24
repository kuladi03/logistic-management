package com.gl.user_service.dto.response;

import com.gl.user_service.entity.Role;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserDTO {
    private UUID id;

    private String fullName;
    private String email;
    private String phone;
    private Role role;

    private Instant createdAt;
    private Instant updatedAt;
}
