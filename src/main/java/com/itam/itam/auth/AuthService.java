package com.itam.itam.auth;

import com.itam.itam.auth.dto.SignInRequest;
import com.itam.itam.auth.dto.SignInResponse;
import com.itam.itam.user.dto.UserResponse;

/** Authentication use cases for browser clients. */
public interface AuthService {

    /** Authenticates credentials and returns a signed access token. */
    SignInResponse signIn(SignInRequest request);

    /** Authenticates credentials and returns browser session tokens. */
    AuthSession signInSession(SignInRequest request);

    /** Renews a browser session from a valid refresh token identity. */
    AuthSession refreshSession(AuthenticatedUser authenticatedUser);

    /** Returns the currently authenticated user's public profile. */
    UserResponse currentUser(AuthenticatedUser authenticatedUser);
}
