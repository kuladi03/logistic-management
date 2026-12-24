package com.gl.user_service;

import com.gl.user_service.controller.UserController;
import com.gl.user_service.dto.response.UserDTO;
import com.gl.user_service.service.UserService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.nio.file.attribute.UserDefinedFileAttributeView;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class UserControllerTest {
    @Mock
    public UserService userService;

    @InjectMocks
    public UserController userController;

    @Test
    void testGetUser(){
//        arrange
//          Prepare the input
        UUID id = UUID.randomUUID();

//          Prepare the expected data
        UserDTO userDTO = new UserDTO();
        userDTO.setId(id);
        userDTO.setFullName("Aditya Kulkarni");

//          tell what to expect
        when(userService.getUser(id)).thenReturn(userDTO);

//        act
        ResponseEntity<UserDTO> response = userController.getUser(id);

//        assert
        assertEquals(HttpStatus.OK,response.getStatusCode());
        assertEquals(userDTO.getFullName(),response.getBody().getFullName());

//        verify

        verify(userService).getUser(id);
        verifyNoMoreInteractions(userService);
    }
}
