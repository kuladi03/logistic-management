package com.gl.user_service.dto.request;

import com.gl.user_service.entity.Role;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class UserRequestDTO {
    private String fullName;
    private String email;
    private String phone;
    private String password;
}
