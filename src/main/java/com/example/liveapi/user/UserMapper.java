package com.example.liveapi.user;

import com.example.liveapi.user.dto.UserRequest;
import com.example.liveapi.user.dto.UserResponse;
import org.springframework.stereotype.Component;

/** Converts between the persistence model and the API representation. */
@Component
public class UserMapper {

    public UserResponse toResponse(User user) {
        return new UserResponse(user.getId(), user.getName(), user.getEmail(),
                user.getCreatedAt(), user.getUpdatedAt());
    }

    public User toEntity(UserRequest request) {
        User user = new User();
        applyRequest(user, request);
        return user;
    }

    public void applyRequest(User user, UserRequest request) {
        user.setName(request.name());
        user.setEmail(request.email());
    }
}
