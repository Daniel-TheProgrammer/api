package com.example.liveapi.user;

import org.springframework.stereotype.Repository;

@Repository 
public interface UserRepository extends org.springframework.data.jpa.repository.JpaRepository<User, Long> {
    
}
