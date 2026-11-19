package com.example.liveapi.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.liveapi.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;

/** Repository slice against a real PostgreSQL migrated by Flyway. */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(TestcontainersConfiguration.class)
class UserRepositoryTest {

    @Autowired
    private UserRepository userRepository;

    @Test
    void findByEmailIgnoreCaseMatchesRegardlessOfCase() {
        userRepository.saveAndFlush(user("Jane", "Jane@Example.com"));

        assertThat(userRepository.findByEmailIgnoreCase("jane@example.COM"))
                .isPresent()
                .get()
                .extracting(User::getName)
                .isEqualTo("Jane");
        assertThat(userRepository.existsByEmailIgnoreCase("JANE@example.com")).isTrue();
    }

    @Test
    void timestampsArePopulatedOnInsert() {
        User saved = userRepository.saveAndFlush(user("Jane", "jane@example.com"));

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getCreatedAt()).isNotNull();
        assertThat(saved.getUpdatedAt()).isNotNull();
    }

    @Test
    void duplicateEmailIsRejectedByDatabase() {
        userRepository.saveAndFlush(user("Jane", "jane@example.com"));

        assertThatThrownBy(() -> userRepository.saveAndFlush(user("Other", "jane@example.com")))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    private static User user(String name, String email) {
        User u = new User();
        u.setName(name);
        u.setEmail(email);
        return u;
    }
}
