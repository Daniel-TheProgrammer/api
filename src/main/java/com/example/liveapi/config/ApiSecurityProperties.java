package com.example.liveapi.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Credentials for the single API client. Bound from {@code app.security.*};
 * the prod profile requires them from the environment with no default.
 */
@ConfigurationProperties(prefix = "app.security")
public record ApiSecurityProperties(String user, String password) {
}
