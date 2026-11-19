package com.example.liveapi.user;

import com.example.liveapi.user.dto.UserRequest;
import com.example.liveapi.user.dto.UserResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Business operations on users. Controllers delegate here and never touch the
 * repository directly, so persistence details stay in one place.
 */
@Service
@Transactional(readOnly = true)
public class UserService {

    private final UserRepository userRepository;
    private final UserMapper userMapper;

    public UserService(UserRepository userRepository, UserMapper userMapper) {
        this.userRepository = userRepository;
        this.userMapper = userMapper;
    }

    public Page<UserResponse> findAll(Pageable pageable) {
        return userRepository.findAll(pageable).map(userMapper::toResponse);
    }

    public UserResponse findById(Long id) {
        return userMapper.toResponse(requireUser(id));
    }

    @Transactional
    public UserResponse create(UserRequest request) {
        assertEmailAvailable(request.email(), null);
        // flush so generated columns (id, timestamps) are populated before mapping
        User saved = userRepository.saveAndFlush(userMapper.toEntity(request));
        return userMapper.toResponse(saved);
    }

    @Transactional
    public UserResponse update(Long id, UserRequest request) {
        User user = requireUser(id);
        assertEmailAvailable(request.email(), id);
        userMapper.applyRequest(user, request);
        return userMapper.toResponse(userRepository.saveAndFlush(user));
    }

    @Transactional
    public void delete(Long id) {
        userRepository.delete(requireUser(id));
    }

    private User requireUser(Long id) {
        return userRepository.findById(id).orElseThrow(() -> new UserNotFoundException(id));
    }

    private void assertEmailAvailable(String email, Long currentUserId) {
        userRepository.findByEmailIgnoreCase(email)
                .filter(existing -> !existing.getId().equals(currentUserId))
                .ifPresent(existing -> {
                    throw new EmailAlreadyUsedException(email);
                });
    }
}
