package com.gl.user_service.service.impl;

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
import com.gl.user_service.kafka.event.UserCreatedEvent;
import com.gl.user_service.kafka.producer.UserEventProducer;
import com.gl.user_service.repository.UserRepository;
import com.gl.user_service.security.JwtService;
import com.gl.user_service.service.UserService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class UserServiceImpl implements UserService {
    private final UserRepository userRepository;
    private final Mapper mapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final UserEventProducer userEventProducer;

    public UserServiceImpl(UserRepository userRepository, Mapper mapper, PasswordEncoder passwordEncoder, JwtService jwtService, UserEventProducer userEventProducer){
        this.userRepository = userRepository;
        this.mapper = mapper;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.userEventProducer = userEventProducer;
    }
    @Override
    public UserDTO getUser(UUID id) {
        return mapper
                .ToDTO(findActiveUserById(id));
    }

    @Override
    public List<UserDTO> getAllUsers() {
        List<User> users = userRepository
                .findAll();
        List<UserDTO> userDTOs = users
                .stream()
                .filter(user -> !user.isDeleted())
                .map(user -> mapper.ToDTO(user))
                .toList();
        return userDTOs;
    }

    @Override
    public UserDTO updateUser(UUID id, UserUpdateDTO userUpdateDTO) {
        User user = findActiveUserById(id);

        if(userUpdateDTO.getFullName() != null){
            user.setFullName(userUpdateDTO.getFullName());
        }

        if(userUpdateDTO.getEmail() != null){
            user.setEmail(userUpdateDTO.getEmail());
        }

        if(userUpdateDTO.getPhone() != null){
            user.setPhone(userUpdateDTO.getPhone());
        }

        if(userUpdateDTO.getPassword() != null && !userUpdateDTO.getPassword().isBlank()){
            String hashedPassword = passwordEncoder.encode(userUpdateDTO.getPassword());
            user.setPassword(hashedPassword);
        }

        user.setUpdatedAt(Instant.now());
        User savedUser = userRepository.save(user);
        publishUserEvent(savedUser, "USER_UPDATED");
        return mapper.ToDTO(savedUser);
    }

    @Override
    public void softDeleteUser(UUID id) {
        User user = findActiveUserById(id);

        user.setDeleted(true);
        user.setActive(false);
        user.setUpdatedAt(Instant.now());
        User savedUser = userRepository.save(user);
        publishUserEvent(savedUser, "USER_DELETED");
    }

    @Override
    public void hardDeleteUser(UUID id) {
        // use count if deleted use 1 else 0
        User user = userRepository
                .findById(id)
                .orElseThrow(() -> new UserNotFound("User with Id : " + id + " not found."));
        userRepository.delete(user);
        // Publish only after the permanent deletion has succeeded.
        publishUserEvent(user, "USER_PERMANENTLY_DELETED");
    }

    @Override
    public Page<UserDTO> findAllUsers(int page, int size , Role role , String sortBy, String sortOrder) {

        Sort sort = Sort.unsorted();

        if(sortBy != null && !sortBy.isBlank()){
            Sort.Direction sortDirection =
                    "ASC".equalsIgnoreCase(sortOrder) ? Sort.Direction.ASC : Sort.Direction.DESC;

            sort = Sort.by(sortDirection, sortBy);
        }

        Pageable pageable = PageRequest.of(
                page,
                size,
                sort
        );

        Page<User> userPage = null;

        if(role != null){
            userPage = userRepository.findByRoleAndIsDeleted(
                    role,false,pageable
            );
        } else {
            userPage = userRepository.findByIsDeleted(false, pageable);
        }

        return userPage.map(user -> mapper.ToDTO(user));
    }

    @Override
    public UserDTO registerUser(UserRequestDTO userRequestDTO) {
        String email = userRequestDTO.getEmail();
        if(userRepository.existsByEmail(email)){
            throw new EmailAlreadyExists("User with email : " + email + " already exists. Please use different email.");
        }

        String hashedPassword = passwordEncoder.encode(userRequestDTO.getPassword());
        userRequestDTO.setPassword(hashedPassword);
        return createUser(userRequestDTO);

    }

    @Override
    public UserLoginResponseDTO loginUser(UserLoginRequestDTO userLoginRequestDTO) {
        String email = userLoginRequestDTO.getEmail();
        User user = userRepository.findByEmail(email)
                .filter(existingUser -> !existingUser.isDeleted())
                .filter(User::isActive)
                .orElseThrow(() -> new UserDoesNotExists("User with email : " + email + " does not exists. Please enter correct email."));

        if(!passwordEncoder.matches(userLoginRequestDTO.getPassword(), user.getPassword())){
            throw new IncorrectPassword("Password is incorrect.");
        }

        String token = jwtService.generateToken(user.getId(), user.getRole().name());
            return UserLoginResponseDTO.builder()
                .token(token)
                .user(mapper.ToDTO(user))
                .build();
    }

    public User findActiveUserById(UUID id){
        return userRepository
                .findById(id)
                .filter(user -> !user.isDeleted())
                .filter(User::isActive)
                .orElseThrow(() -> new UserNotFound("User with Id : " + id + " not found."));
    }


    private UserDTO createUser(UserRequestDTO userRequestDTO) {
        User user = mapper
                .ToEntity(userRequestDTO);
        user.setRole(Role.CUSTOMER);
        // Persist first so consumers only hear about users that were successfully created.
        User savedUser = userRepository.save(user);
        UserDTO userDTO = mapper.ToDTO(savedUser);

        // Publish the safe user fields needed by other services; credentials never leave this service.
        publishUserEvent(savedUser, "USER_CREATED");

        return userDTO;
    }

    /** Build one sanitized event shape for create, update, and delete changes. */
    private void publishUserEvent(User user, String eventType) {
        UserCreatedEvent event = new UserCreatedEvent(
                UUID.randomUUID(),
                eventType,
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getRole().name()
        );

        // Kafka delivery is asynchronous; a failed publish is logged for operational follow-up.
        var publish = userEventProducer.publishUserCreated(event);
        if (publish == null) {
            return;
        }
        publish.whenComplete((result, exception) -> {
            if (exception != null) {
                org.slf4j.LoggerFactory.getLogger(UserServiceImpl.class)
                        .error("Failed to publish {} event for userId: {}", eventType, user.getId(), exception);
            } else {
                org.slf4j.LoggerFactory.getLogger(UserServiceImpl.class)
                        .info("{} event published. UserId: {}, Topic: {}, Partition: {}, Offset: {}",
                                eventType, user.getId(), result.getRecordMetadata().topic(),
                                result.getRecordMetadata().partition(), result.getRecordMetadata().offset());
            }
        });
    }

}
