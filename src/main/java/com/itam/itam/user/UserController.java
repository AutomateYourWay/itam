package com.itam.itam.user;

import com.itam.itam.user.dto.UserRequest;
import com.itam.itam.user.dto.UserResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/users")
@Tag(name = "Users", description = "Tenant-scoped user directory management.")
public class UserController {

  private final UserService userService;

  public UserController(UserService userService) {
    this.userService = userService;
  }

  @GetMapping
  @Operation(summary = "List users")
  public List<UserResponse> list() {
    return userService.list();
  }

  @GetMapping("/{id}")
  @Operation(summary = "Get a user")
  public UserResponse get(@PathVariable UUID id) {
    return userService.get(id);
  }

  @PostMapping
  @Operation(summary = "Create a user")
  public ResponseEntity<UserResponse> create(@Valid @RequestBody UserRequest request) {
    UserResponse response = userService.create(request);
    return ResponseEntity.created(URI.create("/api/users/" + response.id())).body(response);
  }

  @PutMapping("/{id}")
  @Operation(summary = "Update a user")
  public UserResponse update(@PathVariable UUID id, @Valid @RequestBody UserRequest request) {
    return userService.update(id, request);
  }

  @DeleteMapping("/{id}")
  @Operation(summary = "Delete a user")
  public ResponseEntity<Void> delete(@PathVariable UUID id) {
    userService.delete(id);
    return ResponseEntity.noContent().build();
  }
}
