package com.gl.user_service;

import com.gl.user_service.dto.request.UserLoginRequestDTO;
import com.gl.user_service.dto.request.UserRequestDTO;
import com.gl.user_service.dto.request.UserUpdateDTO;
import com.gl.user_service.dto.response.UserDTO;
import com.gl.user_service.dto.response.UserLoginResponseDTO;
import com.gl.user_service.entity.Role;
import com.gl.user_service.entity.User;
import com.gl.user_service.exception.EmailAlreadyExists;
import com.gl.user_service.exception.IncorrectPassword;
import com.gl.user_service.exception.UserDoesNotExists;
import com.gl.user_service.exception.UserNotFound;
import com.gl.user_service.mapper.Mapper;
import com.gl.user_service.kafka.producer.UserEventProducer;
import org.mockito.Answers;
import com.gl.user_service.repository.UserRepository;
import com.gl.user_service.security.JwtService;
import com.gl.user_service.service.impl.UserServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.*;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class UserServiceTest {
    @Mock
    private UserRepository userRepository;
    @InjectMocks
    private UserServiceImpl userService;
    @Mock
    private Mapper mapper;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private JwtService jwtService;
    @Mock(answer = Answers.RETURNS_DEEP_STUBS)
    private UserEventProducer userEventProducer;
    @Test
    void checkUser() {

        // Arrange
        UUID id = UUID.randomUUID();

        User user = new User();
        user.setRole(Role.CUSTOMER);
        user.setDeleted(false);
        user.setActive(true);

        when(userRepository.findById(id))
                .thenReturn(Optional.of(user));

        // Act
        User result = userService.findActiveUserById(id);

        // Assert
        assertNotNull(result);
        assertEquals(user, result);

        verify(userRepository).findById(id);
    }

    @Test
    void testGetUser() {
//        Arrange

        UUID id = UUID.randomUUID();

        User user = new User();
        user.setRole(Role.CUSTOMER);
        user.setDeleted(false);
        user.setActive(true);

        UserDTO expected = new UserDTO();

        when(userRepository.findById(id)).thenReturn(Optional.of(user));
        when(mapper.ToDTO(user)).thenReturn(expected);
//        act

        UserDTO result = userService.getUser(id);

//        assert

        assertNotNull(result);
        assertEquals(mapper
                .ToDTO(user), result);

        verify(userRepository).findById(id);

    }

    @Test
    void testUpdateUser() {
        UUID id = UUID.randomUUID();
        UserUpdateDTO userUpdateDTO = new UserUpdateDTO();
        userUpdateDTO.setFullName("Aditya Updated");
        userUpdateDTO.setEmail("abc123@gmail.com");
        String oldPassword = "1234567890";
        userUpdateDTO.setPassword(oldPassword);
        String hashedPassword = "hashedPassword";
        userUpdateDTO.setPhone("1234567890");

        User user = new User();
        user.setRole(Role.CUSTOMER);
        user.setId(id);
        user.setFullName("Aditya");
        user.setEmail("qazmlp123@gmail.com");
        user.setPhone("0987654321");
        user.setPassword(oldPassword);
        user.setActive(true);
        user.setDeleted(false);

        UserDTO userDTO = new UserDTO();
        userDTO.setId(id);
        userDTO.setFullName(userUpdateDTO.getFullName());
        userDTO.setEmail(userUpdateDTO.getEmail());
        userDTO.setPhone(userUpdateDTO.getPhone());

        when(userRepository.findById(id)).thenReturn(Optional.of(user));
        when(passwordEncoder.encode(oldPassword)).thenReturn(hashedPassword);
        when(userRepository.save(user)).thenReturn(user);
        when(mapper.ToDTO(user)).thenReturn(userDTO);

        UserDTO result = userService.updateUser(id, userUpdateDTO);

        assertNotNull(result);
        assertEquals(userDTO.getId(),result.getId());
        assertEquals(userUpdateDTO.getFullName(), result.getFullName());
        assertEquals(userUpdateDTO.getEmail(), result.getEmail());
        assertEquals(userUpdateDTO.getPhone(), result.getPhone());

        verify(userRepository).findById(id);
        verify(passwordEncoder).encode(oldPassword);
        verify(userRepository).save(user);
        verify(mapper).ToDTO(user);

    }

    @Test
    void testSoftDelete(){
//        arrange

//          Prepare the input

        UUID id = UUID.randomUUID();

//        Prepare the expected data

        User user = new User();
        user.setRole(Role.CUSTOMER);
        user.setDeleted(false);
        user.setActive(true);

//        Tell what to return

        when(userRepository.findById(id)).thenReturn(Optional.of(user));
        when(userRepository.save(user)).thenReturn(user);

//      act

        userService.softDeleteUser(id);

//      assert

        assertFalse(user.isActive());
        assertTrue(user.isDeleted());
        assertNotNull(user.getUpdatedAt());


//        verify

        verify(userRepository).findById(id);
        verify(userRepository).save(user);
    }

    @Test
    void testHardDelete(){
//        Arrange
//          Prepare the input

        UUID id = UUID.randomUUID();

//          Prepare the expected data

        User user = new User();
        user.setRole(Role.CUSTOMER);

//          tell what to return

        when(userRepository.findById(id)).thenReturn(Optional.of(user));

//        act

        userService.hardDeleteUser(id);

//        assert : there will be no assert as the data will be removed

//        verify

        verify(userRepository).delete(user);

    }

    @Test
    void testGetAllUsers(){

//        Arrange
//          Input : there will be no input
//          prepare the expected data
        List<UserDTO> userDTOs = new ArrayList<>();

//        tell what to return
        List<User> users = new ArrayList<>();

        when(userRepository.findAll()).thenReturn(users);

//        act
        List<UserDTO> result = new ArrayList<>();
        result = userService.getAllUsers();

//        assert

        assertNotNull(result);
        assertEquals(userDTOs,result);

//        verify
        verify(userRepository).findAll();
    }

    @Test
    void testFindActiveUserById(){
//        arrange

//          Prepare the input
        UUID id = UUID.randomUUID();

//          Prepare the expected data
        User user = new User();
        user.setActive(true);
        user.setDeleted(false);

//        tell what to expect

        when(userRepository.findById(id)).thenReturn(Optional.of(user));

//        act

        User result = userService.findActiveUserById(id);

//        assert

        assertNotNull(result);
        assertEquals(result , user);

//        verify

        verify(userRepository).findById(id);
    }

    @Test
    void testFindActiveUserById_UserIsInActive(){
        UUID id = UUID.randomUUID();
        User user = new User();
        user.setActive(false);
        user.setDeleted(true);

        when(userRepository.findById(id)).thenReturn(Optional.empty());

        assertThrows(UserNotFound.class, () -> userService.findActiveUserById(id));

        verify(userRepository).findById(id);
    }

    @Test
    void testRegisterUser_EmailExists(){
//        Arrange
//          Take the input
        UserRequestDTO userRequestDTO = new UserRequestDTO();
        userRequestDTO.setEmail("abc123@gmail.com");
        userRequestDTO.setPassword("1234567890");

//          tell what is the expected behavior

        when(userRepository.existsByEmail(userRequestDTO.getEmail())).thenReturn(true);


//      act & assert

        assertThrows(EmailAlreadyExists.class, () -> userService.registerUser(userRequestDTO));

//        Verify

        verify(userRepository).existsByEmail(userRequestDTO.getEmail());

        verify(passwordEncoder,never()).encode(anyString());
        verify(userRepository,never()).save(any(User.class));
//
    }

    @Test
    void testRegisterUser_EmailDoesNotExists() {

        // Arrange
        UserRequestDTO userRequestDTO = new UserRequestDTO();
        userRequestDTO.setEmail("abc123@gmail.com");
        String originalPassword = "1234567890";
        userRequestDTO.setPassword(originalPassword);

        String hashedPassword = "hashedPassword";

        User user = new User();
        user.setId(UUID.randomUUID());
        user.setEmail(userRequestDTO.getEmail());
        user.setPassword(hashedPassword);

        UserDTO userDTO = new UserDTO();
        userDTO.setId(user.getId());
        userDTO.setEmail(user.getEmail());

        when(userRepository.existsByEmail(userRequestDTO.getEmail()))
                .thenReturn(false);

        when(passwordEncoder.encode(userRequestDTO.getPassword()))
                .thenReturn(hashedPassword);

        when(mapper.ToEntity(userRequestDTO)).thenReturn(user);
        when(userRepository.save(user)).thenReturn(user);
        when(mapper.ToDTO(user)).thenReturn(userDTO);

        // Act
        UserDTO result = userService.registerUser(userRequestDTO);

        // Assert
        assertNotNull(result);
        assertEquals(userDTO.getId(), result.getId());
        assertEquals(userDTO.getEmail(), result.getEmail());

        // Verify
        ArgumentCaptor<UserRequestDTO> captor =
                ArgumentCaptor.forClass(UserRequestDTO.class);

        verify(userRepository).existsByEmail(userRequestDTO.getEmail());
        verify(passwordEncoder).encode(originalPassword);
        verify(mapper).ToEntity(captor.capture());
        verify(userRepository).save(user);
        verify(mapper).ToDTO(user);

        assertEquals(hashedPassword, captor.getValue().getPassword());
    }

    @Test
    void testLoginUser_EmailDoesNotExists(){
        UserLoginRequestDTO userLoginRequestDTO = new UserLoginRequestDTO();
        String email = "abc1223@gmail.com";
        userLoginRequestDTO.setEmail(email);
        userLoginRequestDTO.setPassword("1234567890");

        User user = new User();
        user.setId(UUID.randomUUID());

        when(userRepository.findByEmail(userLoginRequestDTO.getEmail())).thenReturn(Optional.empty());

        assertThrows(UserDoesNotExists.class, () -> userService.loginUser(userLoginRequestDTO));

        verify(userRepository).findByEmail(email);

        verify(passwordEncoder,never()).encode(anyString());
        verify(jwtService,never()).generateToken(user.getId(),"CUSTOMER");
    }

    @Test
    void testLoginUser_UserIsDeleted(){
//        Arrange
        UserLoginRequestDTO userLoginRequestDTO = new UserLoginRequestDTO();
        userLoginRequestDTO.setEmail("abc1232@gmail.com");
        userLoginRequestDTO.setPassword("1234567890");

        User user = new User();
        user.setId(UUID.randomUUID());
        user.setEmail(userLoginRequestDTO.getEmail());
        user.setDeleted(true);
        user.setActive(false);
        user.setRole(Role.CUSTOMER);

        when(userRepository.findByEmail(userLoginRequestDTO.getEmail())).thenReturn(Optional.of(user));

        assertThrows(UserDoesNotExists.class, () -> userService.loginUser(userLoginRequestDTO));

        verify(userRepository).findByEmail(userLoginRequestDTO.getEmail());
        verify(passwordEncoder,never()).encode(userLoginRequestDTO.getPassword());
        verify(jwtService,never()).generateToken(user.getId(),user.getRole().toString());
    }

    @Test
    void testLoginUser_EmailExistsAndWrongPassword(){
//        input data

        UserLoginRequestDTO userLoginRequestDTO = new UserLoginRequestDTO();
        String email = "abc1223@gmail.com";
        userLoginRequestDTO.setEmail(email);
        userLoginRequestDTO.setPassword("1234567890");

        String hashedPassword = "hashedPassword";

        User user = new User();
        user.setId(UUID.randomUUID());
        user.setEmail(userLoginRequestDTO.getEmail());
        user.setPassword(hashedPassword);
        user.setActive(true);
        user.setDeleted(false);

        when(userRepository.findByEmail(userLoginRequestDTO.getEmail())).thenReturn(Optional.of(user));
        when(passwordEncoder.matches(userLoginRequestDTO.getPassword(),hashedPassword)).thenReturn(false);

        assertThrows(IncorrectPassword.class, () -> userService.loginUser(userLoginRequestDTO));

        verify(userRepository).findByEmail(email);
        verify(passwordEncoder).matches(userLoginRequestDTO.getPassword(), hashedPassword);

        verify(jwtService,never()).generateToken(user.getId(),"CUSTOMER");
    }

    @Test
    void testLoginUser_ActiveUser(){
        UserLoginRequestDTO userLoginRequestDTO = new UserLoginRequestDTO();
        userLoginRequestDTO.setEmail("abc123@gmail.com");
        userLoginRequestDTO.setPassword("1234567890");

        User user = new User();
        user.setId(UUID.randomUUID());
        user.setEmail(userLoginRequestDTO.getEmail());
        String hashedPassword = "hashedPassword";
        user.setPassword(hashedPassword);
        user.setActive(true);
        user.setDeleted(false);
        user.setRole(Role.CUSTOMER);

        String token = "secret_key";

        UserDTO userDTO = new UserDTO();
        userDTO.setId(user.getId());
        userDTO.setEmail(user.getEmail());
        userDTO.setRole(user.getRole());

        UserLoginResponseDTO userLoginResponseDTO = new UserLoginResponseDTO();
        userLoginResponseDTO.setToken(token);
        userLoginResponseDTO.setUser(userDTO);

        when(userRepository.findByEmail(userLoginRequestDTO.getEmail())).thenReturn(Optional.of(user));
        when(passwordEncoder.matches(userLoginRequestDTO.getPassword(),hashedPassword)).thenReturn(true);
        when(jwtService.generateToken(user.getId(),user.getRole().toString())).thenReturn(token);
        when(mapper.ToDTO(user)).thenReturn(userDTO);

        UserLoginResponseDTO result = userService.loginUser(userLoginRequestDTO);

        assertNotNull(result);
        assertEquals(token, result.getToken());
        assertEquals(userLoginResponseDTO.getUser().getId(),result.getUser().getId());
        assertEquals(userLoginResponseDTO.getUser().getEmail(), result.getUser().getEmail());
        assertEquals(userLoginResponseDTO.getUser().getRole(), result.getUser().getRole());

        verify(userRepository).findByEmail(userLoginRequestDTO.getEmail());
        verify(passwordEncoder).matches(userLoginRequestDTO.getPassword(),hashedPassword);
        verify(jwtService).generateToken(user.getId(),user.getRole().toString());
        verify(mapper).ToDTO(user);
    }

    @Test
    void testFindAllUsers_WithRole() {

        // Arrange
        int page = 0;
        int size = 10;
        Role role = Role.CUSTOMER;
        String sortBy = "email";
        String sortOrder = "ASC";

        Sort sort = Sort.by(Sort.Direction.ASC, sortBy);

        Pageable pageable = PageRequest.of(page, size, sort);

        User user = new User();
        user.setId(UUID.randomUUID());
        user.setEmail("abc123@gmail.com");

        UserDTO userDTO = new UserDTO();
        userDTO.setId(user.getId());
        userDTO.setEmail(user.getEmail());

        Page<User> userPage = new PageImpl<>(List.of(user), pageable, 1);

        when(userRepository.findByRoleAndIsDeleted(role, false, pageable))
                .thenReturn(userPage);

        when(mapper.ToDTO(user)).thenReturn(userDTO);

        // Act
        Page<UserDTO> result = userService.findAllUsers(
                page, size, role, sortBy, sortOrder
        );

        // Assert
        assertNotNull(result);
        assertEquals(1, result.getTotalElements());
        assertEquals(userDTO.getEmail(), result.getContent().get(0).getEmail());

        // Verify
        verify(userRepository).findByRoleAndIsDeleted(role, false, pageable);
        verify(userRepository, never()).findByIsDeleted(anyBoolean(), any(Pageable.class));
        verify(mapper).ToDTO(user);
    }

    @Test
    void testFindAllUsers_WithoutRole() {

        // Arrange
        int page = 0;
        int size = 10;
        Role role = null;
        String sortBy = "email";
        String sortOrder = "ASC";

        Sort sort = Sort.by(Sort.Direction.ASC, sortBy);
        Pageable pageable = PageRequest.of(page, size, sort);

        User user = new User();
        user.setId(UUID.randomUUID());
        user.setEmail("abc123@gmail.com");

        UserDTO userDTO = new UserDTO();
        userDTO.setId(user.getId());
        userDTO.setEmail(user.getEmail());

        Page<User> userPage = new PageImpl<>(List.of(user), pageable, 1);

        when(userRepository.findByIsDeleted(false, pageable))
                .thenReturn(userPage);

        when(mapper.ToDTO(user)).thenReturn(userDTO);

        // Act
        Page<UserDTO> result = userService.findAllUsers(
                page, size, role, sortBy, sortOrder
        );

        // Assert
        assertNotNull(result);
        assertEquals(1, result.getTotalElements());
        assertEquals(1, result.getContent().size());
        assertEquals(userDTO.getEmail(), result.getContent().get(0).getEmail());

        // Verify
        verify(userRepository).findByIsDeleted(false, pageable);

        verify(userRepository, never())
                .findByRoleAndIsDeleted(any(Role.class), anyBoolean(), any(Pageable.class));

        verify(mapper).ToDTO(user);
    }
}
