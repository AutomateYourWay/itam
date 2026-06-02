package com.itam.itam.user;

import com.itam.itam.auth.AuthenticatedUser;
import com.itam.itam.user.dto.UserRequest;
import com.itam.itam.user.dto.UserResponse;
import java.util.List;
import java.util.UUID;

/** Service contract for tenant-scoped user use cases. */
public interface UserService {

    /** Lists users in the current tenant. */
    List<UserResponse> list();

    /** Returns a user from the current tenant by UUID. */
    UserResponse get(UUID id);

    /** Creates a user in the current tenant. */
    UserResponse create(UserRequest request, AuthenticatedUser actor);

    /** Updates a user in the current tenant. */
    UserResponse update(UUID id, UserRequest request, AuthenticatedUser actor);

    /** Deletes a user from the current tenant. */
    void delete(UUID id, AuthenticatedUser actor);
}
