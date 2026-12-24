package com.gl.user_service.mapper;

import com.gl.user_service.dto.request.UserRequestDTO;
import com.gl.user_service.dto.request.UserUpdateDTO;
import com.gl.user_service.dto.response.UserDTO;
import com.gl.user_service.entity.User;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.UUID;

@Component
public class Mapper {
    public UserDTO ToDTO(User user){
        return new UserDTO(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getPhone(),
                user.getRole(),
                user.getCreatedAt(),
                user.getUpdatedAt()
        );
    }

    public User ToEntity(UserRequestDTO userRequestDTO){
        User user = new User();
        user.setId(UUID.randomUUID());
        user.setActive(true);
        user.setDeleted(false);
        user.setCreatedAt(Instant.now());
        user.setUpdatedAt(Instant.now());
        user.setFullName(userRequestDTO.getFullName());
        user.setEmail(userRequestDTO.getEmail());
        user.setPhone(userRequestDTO.getPhone());
        user.setPassword(userRequestDTO.getPassword());
        return user;
    }

    public User ToEntity(UserUpdateDTO userUpdateDTO){
        User user = new User();
        user.setId(UUID.randomUUID());
        user.setActive(true);
        user.setDeleted(false);
        user.setCreatedAt(Instant.now());
        user.setUpdatedAt(Instant.now());
        user.setFullName(userUpdateDTO.getFullName());
        user.setEmail(userUpdateDTO.getEmail());
        user.setPhone(userUpdateDTO.getPhone());
        user.setPassword(userUpdateDTO.getPassword());
        return user;
    }
    }
