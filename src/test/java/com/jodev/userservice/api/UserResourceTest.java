package com.jodev.userservice.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.jodev.userservice.model.api.CreateUserRequest;
import com.jodev.userservice.model.api.UpdateUserRequest;
import com.jodev.userservice.model.api.UserResponse;
import com.jodev.userservice.exception.UserAlreadyExistsException;
import com.jodev.userservice.service.UserService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@WebMvcTest(UserResource.class)
@AutoConfigureMockMvc(addFilters = false)
class UserResourceTest {

    private static final String EMAIL = "test-efg@example.com";
    private static final String PASSWORD = UUID.randomUUID().toString();
    private static final String FIRST_NAME = "TestFirst";
    private static final String LAST_NAME = "TestLast";
    private static final String NICKNAME = "TestNickname";
    private static final String COUNTRY = "RO";
    private static final UUID USER_ID = UUID.randomUUID();
    private static final Instant NOW = Instant.now();

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private UserService userService;

    @Test
    void getUsers_WithoutFilter_ShouldReturnAllUsers() throws Exception {
        UserResponse user = createUserResponse();
        PageRequest pageRequest = PageRequest.of(0, 10, Sort.by("createdAt").descending());
        Page<UserResponse> page = new PageImpl<>(List.of(user));
        when(userService.getAllUsers(pageRequest)).thenReturn(page);

        mockMvc.perform(get("/api/v1/users")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(user.getId().toString()))
                .andExpect(jsonPath("$.content[0].first_name").value(user.getFirstName()))
                .andExpect(jsonPath("$.content[0].email").value(user.getEmail()));
    }

    @Test
    void getUsers_WithFilter_ShouldReturnFilteredUsers() throws Exception {
        UserResponse user = createUserResponse();
        PageRequest pageRequest = PageRequest.of(0, 10, Sort.by("createdAt").descending());
        Page<UserResponse> page = new PageImpl<>(List.of(user));
        when(userService.filterUsers(eq("email:" + EMAIL), eq(pageRequest)))
                .thenReturn(page);

        mockMvc.perform(get("/api/v1/users")
                .param("filterTerm", "email:" + EMAIL)
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(user.getId().toString()))
                .andExpect(jsonPath("$.page.totalElements").value(1));
    }

    @Test
    void getUserById_WhenUserExists_ShouldReturnUser() throws Exception {
        UserResponse user = createUserResponse();
        when(userService.getUserById(USER_ID)).thenReturn(Optional.of(user));
        
        mockMvc.perform(get("/api/v1/users/{id}", USER_ID)
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(user.getId().toString()))
                .andExpect(jsonPath("$.first_name").value(user.getFirstName()))
                .andExpect(jsonPath("$.email").value(user.getEmail()));
    }

    @Test
    void getUserById_WhenUserDoesNotExist_ShouldReturn404() throws Exception {
        when(userService.getUserById(USER_ID)).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/v1/users/{id}", USER_ID)
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound());
    }

    @Test
    void createUser_WithValidData_ShouldReturnCreatedUser() throws Exception {
        CreateUserRequest request = createUserRequest();
        UserResponse response = createUserResponse();
        when(userService.createUser(any(CreateUserRequest.class))).thenReturn(response);
        
        mockMvc.perform(post("/api/v1/users")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(response.getId().toString()))
                .andExpect(jsonPath("$.email").value(response.getEmail()));
    }

    @Test
    void createUser_WithInvalidData_ShouldReturn400() throws Exception {
        CreateUserRequest request = CreateUserRequest.builder().build(); // Empty request
        
        mockMvc.perform(post("/api/v1/users")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createUser_WithExistingEmail_ShouldReturn409() throws Exception {
        CreateUserRequest request = createUserRequest();
        when(userService.createUser(any(CreateUserRequest.class)))
                .thenThrow(new UserAlreadyExistsException("Email already exists"));
        
        mockMvc.perform(post("/api/v1/users")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict());
    }

    @Test
    void updateUser_WithValidData_ShouldReturnUpdatedUser() throws Exception {
        UpdateUserRequest request = createUpdateRequest();
        UserResponse response = createUserResponse();
        when(userService.updateUser(eq(USER_ID), any(UpdateUserRequest.class)))
                .thenReturn(Optional.of(response));
        
        mockMvc.perform(patch("/api/v1/users/{id}", USER_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(response.getId().toString()))
                .andExpect(jsonPath("$.email").value(response.getEmail()));
    }

    @Test
    void updateUser_WhenUserDoesNotExist_ShouldReturn404() throws Exception {
        UpdateUserRequest request = createUpdateRequest();
        when(userService.updateUser(eq(USER_ID), any(UpdateUserRequest.class)))
                .thenReturn(Optional.empty());
        
        mockMvc.perform(patch("/api/v1/users/{id}", USER_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound());
    }

    @Test
    void deleteUser_WhenUserExists_ShouldReturn204() throws Exception {
        when(userService.deleteUser(USER_ID)).thenReturn(true);

        mockMvc.perform(delete("/api/v1/users/{id}", USER_ID))
                .andExpect(status().isNoContent());
    }

    @Test
    void deleteUser_WhenUserDoesNotExist_ShouldReturn404() throws Exception {
        when(userService.deleteUser(USER_ID)).thenReturn(false);

        mockMvc.perform(delete("/api/v1/users/{id}", USER_ID))
                .andExpect(status().isNotFound());
    }

    @Test
    void getUserByEmail_WhenUserExists_ShouldReturnUser() throws Exception {
        UserResponse user = createUserResponse();
        when(userService.getUserByEmail(EMAIL)).thenReturn(Optional.of(user));
        
        mockMvc.perform(get("/api/v1/users/email/{email}", EMAIL)
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(user.getId().toString()))
                .andExpect(jsonPath("$.first_name").value(user.getFirstName()))
                .andExpect(jsonPath("$.email").value(user.getEmail()));
    }

    @Test
    void getUserByEmail_WhenUserDoesNotExist_ShouldReturn404() throws Exception {
        when(userService.getUserByEmail(EMAIL)).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/v1/users/email/{email}", EMAIL)
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound());
    }

    private UserResponse createUserResponse() {
        return UserResponse.builder()
                .id(USER_ID)
                .email(EMAIL)
                .firstName(FIRST_NAME)
                .lastName(LAST_NAME)
                .nickname(NICKNAME)
                .country(COUNTRY)
                .createdAt(NOW)
                .updatedAt(NOW)
                .build();
    }

    private CreateUserRequest createUserRequest() {
        return CreateUserRequest.builder()
                .email(EMAIL)
                .password(PASSWORD)
                .firstName(FIRST_NAME)
                .lastName(LAST_NAME)
                .nickname(NICKNAME)
                .country(COUNTRY)
                .build();
    }

    private UpdateUserRequest createUpdateRequest() {
        return UpdateUserRequest.builder()
                .email(EMAIL)
                .firstName(FIRST_NAME)
                .lastName(LAST_NAME)
                .nickname(NICKNAME)
                .country(COUNTRY)
                .build();
    }
}