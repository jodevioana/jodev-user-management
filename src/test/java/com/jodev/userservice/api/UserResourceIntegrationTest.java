package com.jodev.userservice.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.jodev.userservice.model.api.CreateUserRequest;
import com.jodev.userservice.model.api.UpdateUserRequest;
import com.jodev.userservice.persistence.UserDao;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.UUID;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class UserResourceIntegrationTest {
    
    private static final String EMAIL = "test-efg@example.com";
    private static final String PASSWORD = UUID.randomUUID().toString();
    private static final String FIRST_NAME = "TestFirst";
    private static final String LAST_NAME = "TestLast";
    private static final String NICKNAME = "TestNickname";
    private static final String COUNTRY = "RO";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserDao userDao;

    @AfterEach
    void cleanup() {
        userDao.deleteAll();
    }

    @Test
    void fullUserLifecycle() throws Exception {
        CreateUserRequest createRequest = buildCreateUserRequest();

        //Create user
        MvcResult createResult = mockMvc.perform(post("/api/v1/users")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(createRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value(EMAIL))
                .andReturn();

        String response = createResult.getResponse().getContentAsString();
        UUID userId = UUID.fromString(objectMapper.readTree(response).get("id").asText());

        // Get User
        mockMvc.perform(get("/api/v1/users/{id}", userId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(EMAIL))
                .andExpect(jsonPath("$.first_name").value(FIRST_NAME));

        UpdateUserRequest updateRequest = UpdateUserRequest.builder()
                .firstName("Jane")
                .lastName("Smith")
                .build();

        // Update User
        mockMvc.perform(patch("/api/v1/users/{id}", userId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(updateRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.first_name").value("Jane"))
                .andExpect(jsonPath("$.last_name").value("Smith"))
                .andExpect(jsonPath("$.email").value(EMAIL));

        // Filter Users
        mockMvc.perform(get("/api/v1/users")
                .param("filterTerm", "email:" + EMAIL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].email").value(EMAIL))
                .andExpect(jsonPath("$.content[0].first_name").value("Jane"));

        // Delete User
        mockMvc.perform(delete("/api/v1/users/{id}", userId))
                .andExpect(status().isNoContent());

        // Verify Deletion
        mockMvc.perform(get("/api/v1/users/{id}", userId))
                .andExpect(status().isNotFound());
    }

    @Test
    void createUser_WithDuplicateEmail_ShouldReturnConflict() throws Exception {
        CreateUserRequest request = buildCreateUserRequest().toBuilder()
                .email("duplicate@example.com")
                .build();

        // Create first user
        mockMvc.perform(post("/api/v1/users")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated());

        // Try to create second user with same email
        request = request.toBuilder().nickname("johndoe2").build(); // Different nickname
        mockMvc.perform(post("/api/v1/users")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict());
    }

    @Test
    void getUsersWithPagination() throws Exception {
        // Create multiple users
        for (int i = 0; i < 15; i++) {
            CreateUserRequest request = CreateUserRequest.builder()
                    .email("user" + i + "@example.com")
                    .password(PASSWORD)
                    .firstName("User")
                    .lastName("" + i)
                    .nickname("user" + i)
                    .country(COUNTRY)
                    .build();

            mockMvc.perform(post("/api/v1/users")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isCreated());
        }

        // Test first page
        mockMvc.perform(get("/api/v1/users")
                .param("page", "0")
                .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(10))
                .andExpect(jsonPath("$.page.totalElements").value(15));

        // Test second page
        mockMvc.perform(get("/api/v1/users")
                .param("page", "1")
                .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(5))
                .andExpect(jsonPath("$.page.totalElements").value(15));
    }

    @Test
    void updateNonexistentUser_ShouldReturn404() throws Exception {
        UUID nonexistentId = UUID.randomUUID();
        UpdateUserRequest updateRequest = UpdateUserRequest.builder()
                .firstName("Jane")
                .build();

        mockMvc.perform(patch("/api/v1/users/{id}", nonexistentId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(updateRequest)))
                .andExpect(status().isNotFound());
    }

    @Test
    void getUsersWithSorting() throws Exception {
        // Create users with different first names in non-alphabetical order
        List<CreateUserRequest> userRequests = List.of(
            buildCreateUserRequest("Charlie", "user2@example.com"),
            buildCreateUserRequest("Alice", "user0@example.com"),
            buildCreateUserRequest("Bob", "user1@example.com")
        );

        userRequests.forEach(request -> {
            try {
                mockMvc.perform(post("/api/v1/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isCreated());
            } catch (Exception e) {
                throw new RuntimeException("Failed to create user", e);
            }
        });


        // Test sorting by firstName ascending
        mockMvc.perform(get("/api/v1/users")
                .param("sortBy", "firstName")
                .param("sortDir", "asc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].first_name").value("Alice"))
                .andExpect(jsonPath("$.content[1].first_name").value("Bob"))
                .andExpect(jsonPath("$.content[2].first_name").value("Charlie"));

        // Test sorting by firstName descending
        mockMvc.perform(get("/api/v1/users")
                .param("sortBy", "firstName")
                .param("sortDir", "desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].first_name").value("Charlie"))
                .andExpect(jsonPath("$.content[1].first_name").value("Bob"))
                .andExpect(jsonPath("$.content[2].first_name").value("Alice"));
    }

    @Test
    void getUsersWithSorting_InvalidSortField_ShouldReturn400() throws Exception {
        // Test sorting by invalid sort field
        mockMvc.perform(get("/api/v1/users")
                .param("sortBy", "non-existing-field")
                .param("sortDir", "asc"))
            .andExpect(status().isBadRequest());
    }

    @Test
    void getUserByEmail_WhenUserExists_ShouldReturnUser() throws Exception {
        // Create user
        CreateUserRequest createRequest = buildCreateUserRequest();
        mockMvc.perform(post("/api/v1/users")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(createRequest)))
                .andExpect(status().isCreated());

        // Get user by email
        mockMvc.perform(get("/api/v1/users/email/{email}", EMAIL)
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(EMAIL))
                .andExpect(jsonPath("$.first_name").value(FIRST_NAME))
                .andExpect(jsonPath("$.last_name").value(LAST_NAME));
    }

    @Test
    void getUserByEmail_WhenUserDoesNotExist_ShouldReturn404() throws Exception {
        String nonExistentEmail = "nonexistent@example.com";

        mockMvc.perform(get("/api/v1/users/email/{email}", nonExistentEmail)
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound());
    }

    private CreateUserRequest buildCreateUserRequest() {
        return buildCreateUserRequest(FIRST_NAME, EMAIL);
    }

    private CreateUserRequest buildCreateUserRequest(String firstName, String email) {
        return CreateUserRequest.builder()
            .email(email)
            .password(PASSWORD)
            .firstName(firstName)
            .lastName(LAST_NAME)
            .nickname(NICKNAME)
            .country(COUNTRY)
            .build();
    }
}