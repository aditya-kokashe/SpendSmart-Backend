package com.spendsmart.admin.client;

import com.spendsmart.admin.dto.UserDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@FeignClient(name = "auth-service")
public interface AuthServiceClient {

    @GetMapping("/api/auth/admin/users")
    List<UserDTO> getAllUsers(@RequestHeader("X-User-Email") String email, @RequestHeader("X-User-Role") String role);

    @PutMapping("/api/auth/admin/users/{id}/status")
    void updateUserStatus(@PathVariable Long id, @RequestBody String status, 
                         @RequestHeader("X-User-Email") String email, @RequestHeader("X-User-Role") String role);

    @DeleteMapping("/api/auth/admin/users/{id}")
    void deleteUser(@PathVariable Long id, @RequestHeader("X-User-Email") String email, @RequestHeader("X-User-Role") String role);
}
