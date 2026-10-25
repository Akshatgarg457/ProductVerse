package com.custommarket.backend.security;

import com.custommarket.backend.model.User;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.UserDetails;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JwtServiceTest {

    private static final String SECRET = "Y3VzdG9tbWFya2V0LWRldmVsb3BtZW50LWp3dC1zZWNyZXQtbXVzdC1iZS1hdC1sZWFzdC0zMi1ieXRlcy1sb25n";

    @Test
    void generatesAndValidatesToken() {
        JwtService jwtService = new JwtService(SECRET, 60_000);
        User user = user("testuser");
        UserDetails userDetails = userDetails("testuser");

        String token = jwtService.generateToken(user);

        assertEquals("testuser", jwtService.extractUsername(token));
        assertTrue(jwtService.isTokenValid(token, userDetails));
        assertFalse(jwtService.isTokenValid(token, userDetails("other-user")));
    }

    @Test
    void rejectsExpiredAndMalformedTokens() {
        JwtService expiredJwtService = new JwtService(SECRET, -60_000);
        String expiredToken = expiredJwtService.generateToken(user("testuser"));

        assertFalse(expiredJwtService.isTokenValid(expiredToken, userDetails("testuser")));
        assertFalse(expiredJwtService.isTokenValid("not-a-jwt", userDetails("testuser")));
    }

    private User user(String username) {
        User user = new User();
        user.setUsername(username);
        return user;
    }

    private UserDetails userDetails(String username) {
        return org.springframework.security.core.userdetails.User.withUsername(username)
                .password("encoded-password")
                .authorities("ROLE_USER")
                .build();
    }
}
