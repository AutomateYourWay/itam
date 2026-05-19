package com.itam.itam.auth;

import com.itam.itam.auth.dto.SignInRequest;
import com.itam.itam.auth.dto.SignInResponse;
import com.itam.itam.user.dto.UserResponse;

/** Authentication use cases for browser clients. */
public interface AuthService {

    /** Authenticates credentials and returns a signed access token. */
    SignInResponse signIn(SignInRequest request);

    /** Returns the currently authenticated user's public profile. */
    UserResponse currentUser(AuthenticatedUser authenticatedUser);
}
