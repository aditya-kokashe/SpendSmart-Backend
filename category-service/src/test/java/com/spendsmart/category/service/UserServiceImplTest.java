package com.spendsmart.category.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class UserServiceImplTest {

    private UserServiceImpl userService;

    @BeforeEach
    void setUp() {
        userService = new UserServiceImpl();
    }

    @Test
    void givenValidEmail_whenGetUserIdFromEmail_thenReturnsId() {
        Long userId = userService.getUserIdFromEmail("test@example.com");
        assertThat(userId).isNotNull();
    }

    @Test
    void givenExistingUser_whenGetUserIdFromEmail_thenReturnsSameId() {
        Long userId1 = userService.getUserIdFromEmail("user@example.com");
        assertThat(userId1).isEqualTo(1L);
    }

    @Test
    void givenNewUser_whenGetUserIdFromEmail_thenCreatesAndReturnsId() {
        String email = "newuser@example.com";
        Long userId = userService.getUserIdFromEmail(email);
        assertThat(userId).isNotNull();
        
        String recoveredEmail = userService.getEmailFromUserId(userId);
        assertThat(recoveredEmail).isEqualTo(email);
    }

    @Test
    void givenNullEmail_whenGetUserIdFromEmail_thenThrowsException() {
        assertThatThrownBy(() -> userService.getUserIdFromEmail(null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void givenEmptyEmail_whenGetUserIdFromEmail_thenThrowsException() {
        assertThatThrownBy(() -> userService.getUserIdFromEmail("  "))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void givenValidId_whenGetEmailFromUserId_thenReturnsEmail() {
        String email = userService.getEmailFromUserId(1L);
        assertThat(email).isEqualTo("user@example.com");
    }

    @Test
    void givenNullId_whenGetEmailFromUserId_thenThrowsException() {
        assertThatThrownBy(() -> userService.getEmailFromUserId(null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void givenNonExistentId_whenGetEmailFromUserId_thenReturnsNull() {
        String email = userService.getEmailFromUserId(999L);
        assertThat(email).isNull();
    }
}
