package com.gl.user_service.dto.request;

import com.gl.user_service.entity.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
public class UserUpdateDTO {
   private String fullName;
   private String email;
   private String phone;
   private String password;
}
