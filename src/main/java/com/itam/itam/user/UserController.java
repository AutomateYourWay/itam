package com.itam.itam.user;

import com.itam.itam.auth.AuthenticatedUser;
import com.itam.itam.user.dto.UserRequest;
import com.itam.itam.user.dto.UserResponse;
import com.itam.itam.common.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/v1/users")
@Tag(name = "Users", description = "Tenant-scoped user directory management.")
/** REST API for tenant-scoped user directory operations. */
public class UserController {

    private final UserService userService;

    public UserController(final UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    @Operation(summary = "List users")
    /** Returns users for the current tenant. */
    public ApiResponse<List<UserResponse>> list() {
        return ApiResponse.success(userService.list());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a user")
    /** Returns a user by UUID within the current tenant scope. */
    public ApiResponse<UserResponse> get(@PathVariable final UUID id) {
        return ApiResponse.success(userService.get(id));
    }

    @PostMapping
    @Operation(summary = "Create a user")
    /** Creates a user in the current tenant. */
    public ResponseEntity<ApiResponse<UserResponse>> create(
            @Valid @RequestBody final UserRequest request,
            @AuthenticationPrincipal final AuthenticatedUser authenticatedUser
    ) {
        final UserResponse response = userService.create(request, authenticatedUser);
        return ResponseEntity.created(URI.create("/api/v1/users/" + response.id()))
                .body(ApiResponse.success(response));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a user")
    /** Replaces editable user fields within the current tenant scope. */
    public ApiResponse<UserResponse> update(
            @PathVariable final UUID id,
            @Valid @RequestBody final UserRequest request,
            @AuthenticationPrincipal final AuthenticatedUser authenticatedUser
    ) {
        return ApiResponse.success(userService.update(id, request, authenticatedUser));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a user")
    /** Deletes a user from the current tenant scope. */
    public ResponseEntity<Void> delete(
            @PathVariable final UUID id,
            @AuthenticationPrincipal final AuthenticatedUser authenticatedUser
    ) {
        userService.delete(id, authenticatedUser);
        return ResponseEntity.noContent().build();
    }
}
