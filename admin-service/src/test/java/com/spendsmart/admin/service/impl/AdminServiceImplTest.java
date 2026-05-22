package com.spendsmart.admin.service.impl;

import com.spendsmart.admin.client.AnalyticsServiceClient;
import com.spendsmart.admin.client.AuthServiceClient;
import com.spendsmart.admin.dto.AdminDashboardResponse;
import com.spendsmart.admin.dto.UserDTO;
import com.spendsmart.admin.exception.AdminServiceException;
import com.spendsmart.admin.exception.ServiceUnavailableException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdminServiceImplTest {

    @Mock private AuthServiceClient authServiceClient;
    @Mock private AnalyticsServiceClient analyticsServiceClient;

    @InjectMocks
    private AdminServiceImpl adminService;

    private final String ADMIN_EMAIL = "admin@example.com";
    private final String ADMIN_ROLE = "ADMIN";
    private List<UserDTO> sampleUsers;

    @BeforeEach
    void setUp() {
        sampleUsers = Arrays.asList(
            createUser(1L, "user1@example.com", "User One", "USER", "ACTIVE"),
            createUser(2L, "user2@example.com", "User Two", "USER", "INACTIVE"),
            createUser(3L, "user3@example.com", "User Three", "USER", "ACTIVE")
        );
    }

    private UserDTO createUser(Long id, String email, String name, String role, String status) {
        UserDTO user = new UserDTO();
        user.setId(id);
        user.setEmail(email);
        user.setName(name);
        user.setRole(role);
        user.setStatus(status);
        return user;
    }

    // ================== getAllUsers Tests ==================

    @Test
    void givenValidAdmin_whenGetAllUsers_thenReturnUsers() {
        when(authServiceClient.getAllUsers(ADMIN_EMAIL, ADMIN_ROLE)).thenReturn(sampleUsers);

        List<UserDTO> result = adminService.getAllUsers(ADMIN_EMAIL, ADMIN_ROLE);

        assertThat(result).hasSize(3);
        assertThat(result.get(0).getEmail()).isEqualTo("user1@example.com");
        assertThat(result.get(0).getStatus()).isEqualTo("ACTIVE");
        verify(authServiceClient).getAllUsers(ADMIN_EMAIL, ADMIN_ROLE);
    }

    @Test
    void givenAuthServiceFailure_whenGetAllUsers_thenThrowServiceUnavailableException() {
        when(authServiceClient.getAllUsers(ADMIN_EMAIL, ADMIN_ROLE))
                .thenThrow(new RuntimeException("Auth service unavailable"));

        assertThatThrownBy(() -> adminService.getAllUsers(ADMIN_EMAIL, ADMIN_ROLE))
                .isInstanceOf(ServiceUnavailableException.class)
                .hasMessageContaining("Unable to retrieve user data");

        verify(authServiceClient).getAllUsers(ADMIN_EMAIL, ADMIN_ROLE);
    }

    @Test
    void givenEmptyUserList_whenGetAllUsers_thenReturnEmptyList() {
        when(authServiceClient.getAllUsers(ADMIN_EMAIL, ADMIN_ROLE)).thenReturn(Collections.emptyList());

        List<UserDTO> result = adminService.getAllUsers(ADMIN_EMAIL, ADMIN_ROLE);

        assertThat(result).isEmpty();
        verify(authServiceClient).getAllUsers(ADMIN_EMAIL, ADMIN_ROLE);
    }

    // ================== getAllUsers with Pagination Tests ==================

    @Test
    void givenValidAdmin_whenGetAllUsersWithPagination_thenReturnPaginatedUsers() {
        when(authServiceClient.getAllUsers(ADMIN_EMAIL, ADMIN_ROLE)).thenReturn(sampleUsers);

        List<UserDTO> result = adminService.getAllUsers(ADMIN_EMAIL, ADMIN_ROLE, 0, 2);

        assertThat(result).hasSize(2);
        assertThat(result.get(0).getEmail()).isEqualTo("user1@example.com");
        assertThat(result.get(1).getEmail()).isEqualTo("user2@example.com");
        verify(authServiceClient).getAllUsers(ADMIN_EMAIL, ADMIN_ROLE);
    }

    @Test
    void givenSecondPage_whenGetAllUsersWithPagination_thenReturnSecondPage() {
        when(authServiceClient.getAllUsers(ADMIN_EMAIL, ADMIN_ROLE)).thenReturn(sampleUsers);

        List<UserDTO> result = adminService.getAllUsers(ADMIN_EMAIL, ADMIN_ROLE, 1, 2);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getEmail()).isEqualTo("user3@example.com");
        verify(authServiceClient).getAllUsers(ADMIN_EMAIL, ADMIN_ROLE);
    }

    @Test
    void givenPageBeyondAvailable_whenGetAllUsersWithPagination_thenReturnEmptyList() {
        when(authServiceClient.getAllUsers(ADMIN_EMAIL, ADMIN_ROLE)).thenReturn(sampleUsers);

        List<UserDTO> result = adminService.getAllUsers(ADMIN_EMAIL, ADMIN_ROLE, 5, 2);

        assertThat(result).isEmpty();
        verify(authServiceClient).getAllUsers(ADMIN_EMAIL, ADMIN_ROLE);
    }

    @Test
    void givenDefaultPaginationParams_whenGetAllUsersWithPagination_thenUseNonPaginatedMethod() {
        when(authServiceClient.getAllUsers(ADMIN_EMAIL, ADMIN_ROLE)).thenReturn(sampleUsers);

        List<UserDTO> result = adminService.getAllUsers(ADMIN_EMAIL, ADMIN_ROLE, 0, 1000);

        assertThat(result).hasSize(3);
        verify(authServiceClient).getAllUsers(ADMIN_EMAIL, ADMIN_ROLE);
    }

    @Test
    void givenAuthServiceFailureWithPagination_whenGetAllUsersWithPagination_thenThrowServiceUnavailableException() {
        when(authServiceClient.getAllUsers(ADMIN_EMAIL, ADMIN_ROLE))
                .thenThrow(new RuntimeException("Auth service unavailable"));

        assertThatThrownBy(() -> adminService.getAllUsers(ADMIN_EMAIL, ADMIN_ROLE, 0, 10))
                .isInstanceOf(ServiceUnavailableException.class)
                .hasMessageContaining("Unable to retrieve user data");

        verify(authServiceClient).getAllUsers(ADMIN_EMAIL, ADMIN_ROLE);
    }

    // ================== updateUserStatus Tests ==================

    @Test
    void givenValidStatus_whenUpdateUserStatus_thenCallAuthService() {
        doNothing().when(authServiceClient).updateUserStatus(1L, "ACTIVE", ADMIN_EMAIL, ADMIN_ROLE);

        adminService.updateUserStatus(1L, "ACTIVE", ADMIN_EMAIL, ADMIN_ROLE);

        verify(authServiceClient).updateUserStatus(1L, "ACTIVE", ADMIN_EMAIL, ADMIN_ROLE);
    }

    @Test
    void givenValidInactiveStatus_whenUpdateUserStatus_thenCallAuthService() {
        doNothing().when(authServiceClient).updateUserStatus(1L, "INACTIVE", ADMIN_EMAIL, ADMIN_ROLE);

        adminService.updateUserStatus(1L, "INACTIVE", ADMIN_EMAIL, ADMIN_ROLE);

        verify(authServiceClient).updateUserStatus(1L, "INACTIVE", ADMIN_EMAIL, ADMIN_ROLE);
    }

    @Test
    void givenInvalidStatus_whenUpdateUserStatus_thenThrowAdminServiceException() {
        assertThatThrownBy(() -> adminService.updateUserStatus(1L, "INVALID", ADMIN_EMAIL, ADMIN_ROLE))
                .isInstanceOf(AdminServiceException.class)
                .hasMessageContaining("Invalid status. Use ACTIVE or INACTIVE");

        verify(authServiceClient, never()).updateUserStatus(anyLong(), anyString(), anyString(), anyString());
    }

    @Test
    void givenNullStatus_whenUpdateUserStatus_thenThrowAdminServiceException() {
        assertThatThrownBy(() -> adminService.updateUserStatus(1L, null, ADMIN_EMAIL, ADMIN_ROLE))
                .isInstanceOf(AdminServiceException.class)
                .hasMessageContaining("Invalid status. Use ACTIVE or INACTIVE");

        verify(authServiceClient, never()).updateUserStatus(anyLong(), anyString(), anyString(), anyString());
    }

    @Test
    void givenAuthServiceFailure_whenUpdateUserStatus_thenThrowServiceUnavailableException() {
        doThrow(new RuntimeException("Auth service unavailable"))
                .when(authServiceClient).updateUserStatus(1L, "ACTIVE", ADMIN_EMAIL, ADMIN_ROLE);

        assertThatThrownBy(() -> adminService.updateUserStatus(1L, "ACTIVE", ADMIN_EMAIL, ADMIN_ROLE))
                .isInstanceOf(ServiceUnavailableException.class)
                .hasMessageContaining("Unable to update user status");

        verify(authServiceClient).updateUserStatus(1L, "ACTIVE", ADMIN_EMAIL, ADMIN_ROLE);
    }

    // ================== deleteUser Tests ==================

    @Test
    void givenValidUserId_whenDeleteUser_thenCallAuthService() {
        doNothing().when(authServiceClient).deleteUser(1L, ADMIN_EMAIL, ADMIN_ROLE);

        adminService.deleteUser(1L, ADMIN_EMAIL, ADMIN_ROLE);

        verify(authServiceClient).deleteUser(1L, ADMIN_EMAIL, ADMIN_ROLE);
    }

    @Test
    void givenAuthServiceFailure_whenDeleteUser_thenThrowServiceUnavailableException() {
        doThrow(new RuntimeException("Auth service unavailable"))
                .when(authServiceClient).deleteUser(1L, ADMIN_EMAIL, ADMIN_ROLE);

        assertThatThrownBy(() -> adminService.deleteUser(1L, ADMIN_EMAIL, ADMIN_ROLE))
                .isInstanceOf(ServiceUnavailableException.class)
                .hasMessageContaining("Unable to delete user");

        verify(authServiceClient).deleteUser(1L, ADMIN_EMAIL, ADMIN_ROLE);
    }

    // ================== getDashboard Tests ==================

    @Test
    void givenValidAdmin_whenGetDashboard_thenReturnDashboardWithCorrectStats() {
        when(authServiceClient.getAllUsers(ADMIN_EMAIL, ADMIN_ROLE)).thenReturn(sampleUsers);

        AdminDashboardResponse result = adminService.getDashboard(ADMIN_EMAIL, ADMIN_ROLE);

        assertThat(result.getTotalUsers()).isEqualTo(3);
        assertThat(result.getActiveUsers()).isEqualTo(2);
        assertThat(result.getInactiveUsers()).isEqualTo(1);
        verify(authServiceClient).getAllUsers(ADMIN_EMAIL, ADMIN_ROLE);
    }

    @Test
    void givenAllActiveUsers_whenGetDashboard_thenReturnCorrectStats() {
        List<UserDTO> allActiveUsers = Arrays.asList(
            createUser(1L, "user1@example.com", "User One", "USER", "ACTIVE"),
            createUser(2L, "user2@example.com", "User Two", "USER", "ACTIVE")
        );
        when(authServiceClient.getAllUsers(ADMIN_EMAIL, ADMIN_ROLE)).thenReturn(allActiveUsers);

        AdminDashboardResponse result = adminService.getDashboard(ADMIN_EMAIL, ADMIN_ROLE);

        assertThat(result.getTotalUsers()).isEqualTo(2);
        assertThat(result.getActiveUsers()).isEqualTo(2);
        assertThat(result.getInactiveUsers()).isEqualTo(0);
        verify(authServiceClient).getAllUsers(ADMIN_EMAIL, ADMIN_ROLE);
    }

    @Test
    void givenAllInactiveUsers_whenGetDashboard_thenReturnCorrectStats() {
        List<UserDTO> allInactiveUsers = Arrays.asList(
            createUser(1L, "user1@example.com", "User One", "USER", "INACTIVE"),
            createUser(2L, "user2@example.com", "User Two", "USER", "INACTIVE")
        );
        when(authServiceClient.getAllUsers(ADMIN_EMAIL, ADMIN_ROLE)).thenReturn(allInactiveUsers);

        AdminDashboardResponse result = adminService.getDashboard(ADMIN_EMAIL, ADMIN_ROLE);

        assertThat(result.getTotalUsers()).isEqualTo(2);
        assertThat(result.getActiveUsers()).isEqualTo(0);
        assertThat(result.getInactiveUsers()).isEqualTo(2);
        verify(authServiceClient).getAllUsers(ADMIN_EMAIL, ADMIN_ROLE);
    }

    @Test
    void givenEmptyUserList_whenGetDashboard_thenReturnZeroStats() {
        when(authServiceClient.getAllUsers(ADMIN_EMAIL, ADMIN_ROLE)).thenReturn(Collections.emptyList());

        AdminDashboardResponse result = adminService.getDashboard(ADMIN_EMAIL, ADMIN_ROLE);

        assertThat(result.getTotalUsers()).isEqualTo(0);
        assertThat(result.getActiveUsers()).isEqualTo(0);
        assertThat(result.getInactiveUsers()).isEqualTo(0);
        verify(authServiceClient).getAllUsers(ADMIN_EMAIL, ADMIN_ROLE);
    }

    @Test
    void givenAuthServiceFailure_whenGetDashboard_thenReturnDefaultStats() {
        when(authServiceClient.getAllUsers(ADMIN_EMAIL, ADMIN_ROLE))
                .thenThrow(new RuntimeException("Auth service unavailable"));

        AdminDashboardResponse result = adminService.getDashboard(ADMIN_EMAIL, ADMIN_ROLE);

        assertThat(result.getTotalUsers()).isEqualTo(0);
        assertThat(result.getActiveUsers()).isEqualTo(0);
        assertThat(result.getInactiveUsers()).isEqualTo(0);
        verify(authServiceClient).getAllUsers(ADMIN_EMAIL, ADMIN_ROLE);
    }

    @Test
    void givenMixedStatusUsers_whenGetDashboard_thenCalculateCorrectStats() {
        List<UserDTO> mixedUsers = Arrays.asList(
            createUser(1L, "user1@example.com", "User One", "USER", "ACTIVE"),
            createUser(2L, "user2@example.com", "User Two", "USER", "INACTIVE"),
            createUser(3L, "user3@example.com", "User Three", "USER", "ACTIVE"),
            createUser(4L, "user4@example.com", "User Four", "USER", "INACTIVE"),
            createUser(5L, "user5@example.com", "User Five", "USER", "ACTIVE")
        );
        when(authServiceClient.getAllUsers(ADMIN_EMAIL, ADMIN_ROLE)).thenReturn(mixedUsers);

        AdminDashboardResponse result = adminService.getDashboard(ADMIN_EMAIL, ADMIN_ROLE);

        assertThat(result.getTotalUsers()).isEqualTo(5);
        assertThat(result.getActiveUsers()).isEqualTo(3);
        assertThat(result.getInactiveUsers()).isEqualTo(2);
        verify(authServiceClient).getAllUsers(ADMIN_EMAIL, ADMIN_ROLE);
    }

    // ================== Edge Cases ==================

    @Test
    void givenNullEmail_whenGetAllUsers_thenStillCallAuthService() {
        when(authServiceClient.getAllUsers(null, ADMIN_ROLE)).thenReturn(sampleUsers);

        List<UserDTO> result = adminService.getAllUsers(null, ADMIN_ROLE);

        assertThat(result).hasSize(3);
        verify(authServiceClient).getAllUsers(null, ADMIN_ROLE);
    }

    @Test
    void givenNullRole_whenGetAllUsers_thenStillCallAuthService() {
        when(authServiceClient.getAllUsers(ADMIN_EMAIL, null)).thenReturn(sampleUsers);

        List<UserDTO> result = adminService.getAllUsers(ADMIN_EMAIL, null);

        assertThat(result).hasSize(3);
        verify(authServiceClient).getAllUsers(ADMIN_EMAIL, null);
    }

    @Test
    void givenNullParameters_whenGetDashboard_thenStillAttemptFetch() {
        when(authServiceClient.getAllUsers(null, null)).thenThrow(new RuntimeException("Service error"));

        AdminDashboardResponse result = adminService.getDashboard(null, null);

        assertThat(result.getTotalUsers()).isEqualTo(0);
        assertThat(result.getActiveUsers()).isEqualTo(0);
        assertThat(result.getInactiveUsers()).isEqualTo(0);
        verify(authServiceClient).getAllUsers(null, null);
    }
}
