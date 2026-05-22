package com.spendsmart.admin.dto;

import lombok.Data;

@Data
public class UserDTO {
    private Long id;
    private String email;
    private String name;
    private String role;
    private String status;
}
