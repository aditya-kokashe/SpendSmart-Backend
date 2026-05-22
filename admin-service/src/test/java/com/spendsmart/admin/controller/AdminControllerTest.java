package com.spendsmart.admin.controller;

import com.spendsmart.admin.dto.AdminDashboardResponse;
import com.spendsmart.admin.dto.UserDTO;
import com.spendsmart.admin.service.AdminService;
import com.spendsmart.admin.util.AdminValidationUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = AdminController.class, excludeAutoConfiguration = {
    org.springframework.boot.autoconfigure.security.servlet.SecurityAutoConfiguration.class
})
class AdminControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private AdminService adminService;

    @MockBean
    private AdminValidationUtil adminValidationUtil;

    private List<UserDTO> sampleUsers;
    private AdminDashboardResponse sampleDashboard;

    @BeforeEach
    void setUp() {
        sampleUsers = Arrays.asList(
            createUser(1L, "user1@example.com", "User One", "USER", "ACTIVE"),
            createUser(2L, "user2@example.com", "User Two", "USER", "INACTIVE"),
            createUser(3L, "user3@example.com", "User Three", "USER", "ACTIVE")
        );

        sampleDashboard = new AdminDashboardResponse();
        sampleDashboard.setTotalUsers(3L);
        sampleDashboard.setActiveUsers(2L);
        sampleDashboard.setInactiveUsers(1L);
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
    void givenValidAdmin_whenGetAllUsers_thenReturnUsers() throws Exception {
        doNothing().when(adminValidationUtil).validateAdminAccess(anyString(), anyString(), anyString());
        when(adminService.getAllUsers(anyString(), anyString(), any(), any())).thenReturn(sampleUsers);

        mockMvc.perform(get("/api/admin/users")
                        .header("X-User-Email", "admin@example.com")
                        .header("X-User-Role", "ADMIN")
                        .header("Authorization", "Bearer token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].email").value("user1@example.com"))
                .andExpect(jsonPath("$[0].status").value("ACTIVE"))
                .andExpect(jsonPath("$[1].email").value("user2@example.com"))
                .andExpect(jsonPath("$[1].status").value("INACTIVE"));

        verify(adminValidationUtil).validateAdminAccess("admin@example.com", "ADMIN", "Bearer token");
        verify(adminService).getAllUsers("admin@example.com", "ADMIN", 0, 1000);
    }

    @Test
    void givenValidAdminWithPagination_whenGetAllUsers_thenReturnPaginatedUsers() throws Exception {
        List<UserDTO> paginatedUsers = Arrays.asList(
            createUser(1L, "user1@example.com", "User One", "USER", "ACTIVE"),
            createUser(2L, "user2@example.com", "User Two", "USER", "INACTIVE")
        );
        
        doNothing().when(adminValidationUtil).validateAdminAccess(anyString(), anyString(), anyString());
        when(adminService.getAllUsers(anyString(), anyString(), any(), any())).thenReturn(paginatedUsers);

        mockMvc.perform(get("/api/admin/users")
                        .header("X-User-Email", "admin@example.com")
                        .header("X-User-Role", "ADMIN")
                        .header("Authorization", "Bearer token")
                        .param("page", "0")
                        .param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].email").value("user1@example.com"))
                .andExpect(jsonPath("$[1].email").value("user2@example.com"));

        verify(adminService).getAllUsers("admin@example.com", "ADMIN", 0, 2);
    }

    @Test
    void givenEmptyUserList_whenGetAllUsers_thenReturnEmptyArray() throws Exception {
        doNothing().when(adminValidationUtil).validateAdminAccess(anyString(), anyString(), anyString());
        when(adminService.getAllUsers(anyString(), anyString(), any(), any())).thenReturn(Collections.emptyList());

        mockMvc.perform(get("/api/admin/users")
                        .header("X-User-Email", "admin@example.com")
                        .header("X-User-Role", "ADMIN")
                        .header("Authorization", "Bearer token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(0));

        verify(adminService).getAllUsers("admin@example.com", "ADMIN", 0, 1000);
    }

    @Test
    void givenValidationFailure_whenGetAllUsers_thenThrowException() throws Exception {
        doThrow(new RuntimeException("Access denied"))
                .when(adminValidationUtil).validateAdminAccess(anyString(), anyString(), anyString());

        mockMvc.perform(get("/api/admin/users")
                        .header("X-User-Email", "admin@example.com")
                        .header("X-User-Role", "ADMIN")
                        .header("Authorization", "Bearer token"))
                .andExpect(status().is4xxClientError());

        verify(adminValidationUtil).validateAdminAccess("admin@example.com", "ADMIN", "Bearer token");
        verify(adminService, never()).getAllUsers(anyString(), anyString(), any(), any());
    }

    // ================== updateUserStatus Tests ==================

    @Test
    void givenValidStatus_whenUpdateUserStatus_thenSuccess() throws Exception {
        doNothing().when(adminValidationUtil).validateAdminAccess(anyString(), anyString(), anyString());
        doNothing().when(adminService).updateUserStatus(anyLong(), anyString(), anyString(), anyString());

        mockMvc.perform(put("/api/admin/users/1/status")
                        .header("X-User-Email", "admin@example.com")
                        .header("X-User-Role", "ADMIN")
                        .header("Authorization", "Bearer token")
                        .contentType("application/json")
                        .content("ACTIVE"))
                .andExpect(status().isOk());

        verify(adminValidationUtil).validateAdminAccess("admin@example.com", "ADMIN", "Bearer token");
        verify(adminService).updateUserStatus(1L, "ACTIVE", "admin@example.com", "ADMIN");
    }

    @Test
    void givenValidationFailure_whenUpdateUserStatus_thenThrowException() throws Exception {
        doThrow(new RuntimeException("Access denied"))
                .when(adminValidationUtil).validateAdminAccess(anyString(), anyString(), anyString());

        mockMvc.perform(put("/api/admin/users/1/status")
                        .header("X-User-Email", "admin@example.com")
                        .header("X-User-Role", "ADMIN")
                        .header("Authorization", "Bearer token")
                        .contentType("application/json")
                        .content("ACTIVE"))
                .andExpect(status().is4xxClientError());

        verify(adminValidationUtil).validateAdminAccess("admin@example.com", "ADMIN", "Bearer token");
        verify(adminService, never()).updateUserStatus(anyLong(), anyString(), anyString(), anyString());
    }

    @Test
    void givenServiceFailure_whenUpdateUserStatus_thenThrowException() throws Exception {
        doNothing().when(adminValidationUtil).validateAdminAccess(anyString(), anyString(), anyString());
        doThrow(new RuntimeException("Service unavailable"))
                .when(adminService).updateUserStatus(anyLong(), anyString(), anyString(), anyString());

        mockMvc.perform(put("/api/admin/users/1/status")
                        .header("X-User-Email", "admin@example.com")
                        .header("X-User-Role", "ADMIN")
                        .header("Authorization", "Bearer token")
                        .contentType("application/json")
                        .content("ACTIVE"))
                .andExpect(status().is4xxClientError());

        verify(adminService).updateUserStatus(1L, "ACTIVE", "admin@example.com", "ADMIN");
    }

    // ================== deleteUser Tests ==================

    @Test
    void givenValidUserId_whenDeleteUser_thenSuccess() throws Exception {
        doNothing().when(adminValidationUtil).validateAdminAccess(anyString(), anyString(), anyString());
        doNothing().when(adminService).deleteUser(anyLong(), anyString(), anyString());

        mockMvc.perform(delete("/api/admin/users/1")
                        .header("X-User-Email", "admin@example.com")
                        .header("X-User-Role", "ADMIN")
                        .header("Authorization", "Bearer token"))
                .andExpect(status().isOk());

        verify(adminValidationUtil).validateAdminAccess("admin@example.com", "ADMIN", "Bearer token");
        verify(adminService).deleteUser(1L, "admin@example.com", "ADMIN");
    }

    @Test
    void givenValidationFailure_whenDeleteUser_thenThrowException() throws Exception {
        doThrow(new RuntimeException("Access denied"))
                .when(adminValidationUtil).validateAdminAccess(anyString(), anyString(), anyString());

        mockMvc.perform(delete("/api/admin/users/1")
                        .header("X-User-Email", "admin@example.com")
                        .header("X-User-Role", "ADMIN")
                        .header("Authorization", "Bearer token"))
                .andExpect(status().is4xxClientError());

        verify(adminValidationUtil).validateAdminAccess("admin@example.com", "ADMIN", "Bearer token");
        verify(adminService, never()).deleteUser(anyLong(), anyString(), anyString());
    }

    @Test
    void givenServiceFailure_whenDeleteUser_thenThrowException() throws Exception {
        doNothing().when(adminValidationUtil).validateAdminAccess(anyString(), anyString(), anyString());
        doThrow(new RuntimeException("User not found"))
                .when(adminService).deleteUser(anyLong(), anyString(), anyString());

        mockMvc.perform(delete("/api/admin/users/1")
                        .header("X-User-Email", "admin@example.com")
                        .header("X-User-Role", "ADMIN")
                        .header("Authorization", "Bearer token"))
                .andExpect(status().is4xxClientError());

        verify(adminService).deleteUser(1L, "admin@example.com", "ADMIN");
    }

    // ================== getDashboard Tests ==================

    @Test
    void givenValidAdmin_whenGetDashboard_thenReturnDashboard() throws Exception {
        doNothing().when(adminValidationUtil).validateAdminAccess(anyString(), anyString(), anyString());
        when(adminService.getDashboard(anyString(), anyString())).thenReturn(sampleDashboard);

        mockMvc.perform(get("/api/admin/dashboard")
                        .header("X-User-Email", "admin@example.com")
                        .header("X-User-Role", "ADMIN")
                        .header("Authorization", "Bearer token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalUsers").value(3))
                .andExpect(jsonPath("$.activeUsers").value(2))
                .andExpect(jsonPath("$.inactiveUsers").value(1));

        verify(adminValidationUtil).validateAdminAccess("admin@example.com", "ADMIN", "Bearer token");
        verify(adminService).getDashboard("admin@example.com", "ADMIN");
    }

    @Test
    void givenEmptyDashboard_whenGetDashboard_thenReturnZeroStats() throws Exception {
        AdminDashboardResponse emptyDashboard = new AdminDashboardResponse();
        emptyDashboard.setTotalUsers(0L);
        emptyDashboard.setActiveUsers(0L);
        emptyDashboard.setInactiveUsers(0L);

        doNothing().when(adminValidationUtil).validateAdminAccess(anyString(), anyString(), anyString());
        when(adminService.getDashboard(anyString(), anyString())).thenReturn(emptyDashboard);

        mockMvc.perform(get("/api/admin/dashboard")
                        .header("X-User-Email", "admin@example.com")
                        .header("X-User-Role", "ADMIN")
                        .header("Authorization", "Bearer token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalUsers").value(0))
                .andExpect(jsonPath("$.activeUsers").value(0))
                .andExpect(jsonPath("$.inactiveUsers").value(0));

        verify(adminService).getDashboard("admin@example.com", "ADMIN");
    }

    @Test
    void givenValidationFailure_whenGetDashboard_thenThrowException() throws Exception {
        doThrow(new RuntimeException("Access denied"))
                .when(adminValidationUtil).validateAdminAccess(anyString(), anyString(), anyString());

        mockMvc.perform(get("/api/admin/dashboard")
                        .header("X-User-Email", "admin@example.com")
                        .header("X-User-Role", "ADMIN")
                        .header("Authorization", "Bearer token"))
                .andExpect(status().is4xxClientError());

        verify(adminValidationUtil).validateAdminAccess("admin@example.com", "ADMIN", "Bearer token");
        verify(adminService, never()).getDashboard(anyString(), anyString());
    }

    @Test
    void givenServiceFailure_whenGetDashboard_thenThrowException() throws Exception {
        doNothing().when(adminValidationUtil).validateAdminAccess(anyString(), anyString(), anyString());
        doThrow(new RuntimeException("Service unavailable"))
                .when(adminService).getDashboard(anyString(), anyString());

        mockMvc.perform(get("/api/admin/dashboard")
                        .header("X-User-Email", "admin@example.com")
                        .header("X-User-Role", "ADMIN")
                        .header("Authorization", "Bearer token"))
                .andExpect(status().is4xxClientError());

        verify(adminService).getDashboard("admin@example.com", "ADMIN");
    }
}
