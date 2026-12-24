package com.gl.user_service.service;

import com.gl.user_service.dto.request.UserLoginRequestDTO;
import com.gl.user_service.dto.request.UserRequestDTO;
import com.gl.user_service.dto.request.UserUpdateDTO;
import com.gl.user_service.dto.response.UserDTO;
import com.gl.user_service.dto.response.UserLoginResponseDTO;
import com.gl.user_service.entity.Role;
import com.gl.user_service.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public interface UserService {
    UserDTO getUser(UUID id);
    
    List<UserDTO> getAllUsers();

    UserDTO updateUser(UUID id, UserUpdateDTO userUpdateDTO);

    void softDeleteUser(UUID id);

    void hardDeleteUser(UUID id);

    Page<UserDTO> findAllUsers(int page, int size, Role role, String sortBy, String sortOrder);

    UserDTO registerUser(UserRequestDTO userRequestDTO);

    UserLoginResponseDTO loginUser(UserLoginRequestDTO userLoginRequestDTO);

    User findActiveUserById(UUID id);
}
