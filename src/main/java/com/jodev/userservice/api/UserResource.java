package com.jodev.userservice.api;

import com.jodev.userservice.model.api.ApiError;
import com.jodev.userservice.model.api.CreateUserRequest;
import com.jodev.userservice.model.api.UpdateUserRequest;
import com.jodev.userservice.model.api.UserResponse;
import com.jodev.userservice.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Optional;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Users", description = "User management APIs")
public class UserResource {

    private final UserService userService;

    @Operation(
        summary = "Get all users or search users by filter term",
        description = """
            Returns a paginated list of users.
            Can optionally filter users by a single search term that matches against email, first name, last name, nickname or country.
            Ex: country:RO, firstName:Ioana
        """
    )
    @ApiResponses({
        @ApiResponse(
            responseCode = "200",
            description = "Successfully retrieved users",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = UserResponse.class))
        )
    })
    @GetMapping(produces = "application/json")
    public ResponseEntity<Page<UserResponse>> getUsers(
            @Parameter(description = "Optional term to filter users by email, first name, last name, nickname or country")
            @RequestParam Optional<String> filterTerm,
            @Parameter(description = "Page number (0-based)")
            @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Number of items per page")
            @RequestParam(defaultValue = "10") int size,
            @Parameter(description = "Field to sort by (e.g. createdAt, firstName, lastName, email)")
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @Parameter(description = "Sort direction (asc or desc)")
            @RequestParam(defaultValue = "desc") String sortDir) {

        var sort = sortDir.equalsIgnoreCase("desc") ?
            Sort.by(sortBy).descending() : Sort.by(sortBy).ascending();

        if (filterTerm.isEmpty()) {
            log.debug("GET /api/v1/users - Listing {} number of users for page {}", size, page);
            Page<UserResponse> users = userService.getAllUsers(PageRequest.of(page, size, sort));

            log.debug("GET /api/v1/users - Found {} number of users for page {}", users.getTotalElements(), page);
            return ResponseEntity.ok(users);
        } else {
            log.debug("GET /api/v1/users - Searching by {}, {} number of users for page {}",
                filterTerm.get(), size, page);
            Page<UserResponse> users = userService.filterUsers(
                filterTerm.get(), PageRequest.of(page, size, sort));

            log.debug("GET /api/v1/users - Found {} number of users for page {} during search of {}", users.getTotalElements(), page, filterTerm.get());
            return ResponseEntity.ok(users);
        }
    }

    @Operation(
        summary = "Get a user by ID",
        description = "Returns a single user by their UUID"
    )
    @ApiResponses({
        @ApiResponse(
            responseCode = "200",
            description = "User found",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = UserResponse.class))
        ),
        @ApiResponse(
            responseCode = "404",
            description = "User not found",
            content = @Content
        )
    })
    @GetMapping(value = "/{id}", produces = "application/json")
    public ResponseEntity<UserResponse> getUserById(
            @Parameter(description = "UUID of the user to retrieve")
            @PathVariable UUID id) {
        Optional<UserResponse> user = userService.getUserById(id);
        return user.map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @Operation(
        summary = "Get a user by email",
        description = "Returns a single user by their email address"
    )
    @ApiResponses({
        @ApiResponse(
            responseCode = "200",
            description = "User found",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = UserResponse.class))
        ),
        @ApiResponse(
            responseCode = "404",
            description = "User not found",
            content = @Content
        )
    })
    @GetMapping(value = "/email/{email}", produces = "application/json")
    public ResponseEntity<UserResponse> getUserByEmail(
        @Parameter(description = "Email of the user to retrieve")
        @PathVariable String email) {
        Optional<UserResponse> user = userService.getUserByEmail(email);
        return user.map(ResponseEntity::ok)
            .orElse(ResponseEntity.notFound().build());
    }

    @Operation(
        summary = "Create a new user",
        description = "Creates a new user with the provided details"
    )
    @ApiResponses({
        @ApiResponse(
            responseCode = "201",
            description = "User created successfully",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = UserResponse.class))
        ),
        @ApiResponse(
            responseCode = "400",
            description = "Invalid request body or validation failed",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))
        ),
        @ApiResponse(
            responseCode = "409",
            description = "User with the provided email already exists",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))
        )
    })
    @PostMapping(produces = "application/json", consumes = "application/json")
    public ResponseEntity<UserResponse> createUser(
            @Parameter(description = "User details for creation", required = true)
            @Valid @RequestBody CreateUserRequest user) {
        UserResponse createdUser = userService.createUser(user);

        log.info("POST /api/v1/users - User created with ID {} for email {}", createdUser.getId(), createdUser.getEmail());
        return ResponseEntity.status(HttpStatus.CREATED).body(createdUser);
    }

    @Operation(
        summary = "Update a user",
        description = "Updates an existing user with the provided details. Only provided fields will be updated."
    )
    @ApiResponses({
        @ApiResponse(
            responseCode = "200",
            description = "User updated successfully",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = UserResponse.class))
        ),
        @ApiResponse(
            responseCode = "400",
            description = "Invalid request body or validation failed",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))
        ),
        @ApiResponse(
            responseCode = "404",
            description = "User not found",
            content = @Content
        ),
        @ApiResponse(
            responseCode = "409",
            description = "Email already in use by another user",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))
        )
    })
    @PatchMapping(value = "/{id}", produces = "application/json", consumes = "application/json")
    public ResponseEntity<UserResponse> updateUser(
            @Parameter(description = "UUID of the user to update")
            @PathVariable UUID id,
            @Parameter(description = "User details to update. Only provided fields will be updated.", required = true)
            @Valid @RequestBody UpdateUserRequest user) {
        Optional<UserResponse> updatedUser = userService.updateUser(id, user);

        return updatedUser.map(userResponse -> {
                log.info("PATCH /api/v1/users/{} - User with email {} updated successfully", userResponse.getId(), userResponse.getEmail());
                return ResponseEntity.status(HttpStatus.OK).body(userResponse);
            }).orElse(ResponseEntity.notFound().build());
    }

    @Operation(
        summary = "Delete a user",
        description = "Deletes an existing user by their UUID"
    )
    @ApiResponses({
        @ApiResponse(
            responseCode = "204",
            description = "User deleted successfully"
        ),
        @ApiResponse(
            responseCode = "404",
            description = "User not found",
            content = @Content
        )
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteUser(
            @Parameter(description = "UUID of the user to delete")
            @PathVariable UUID id) {
        boolean deleted = userService.deleteUser(id);

        if (deleted) {
            log.info("DELETE /api/v1/users/{} - User deleted successfully", id);
        }
        return deleted ? ResponseEntity.noContent().build() : ResponseEntity.notFound().build();
    }
} 