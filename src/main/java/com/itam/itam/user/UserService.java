package com.itam.itam.user;

import com.itam.itam.user.dto.UserRequest;
import com.itam.itam.user.dto.UserResponse;
import java.util.List;
import java.util.UUID;

public interface UserService {

  List<UserResponse> list();

  UserResponse get(UUID id);

  UserResponse create(UserRequest request);

  UserResponse update(UUID id, UserRequest request);

  void delete(UUID id);
}
