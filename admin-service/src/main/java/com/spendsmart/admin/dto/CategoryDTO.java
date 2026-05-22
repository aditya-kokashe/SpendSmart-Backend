package com.spendsmart.admin.dto;

import lombok.Data;

@Data
public class CategoryDTO {
    private Long id;
    private Long userId;
    private String name;
    private String type;
    private Double budgetLimit;
    private Boolean isDefault;
    private Boolean isDeleted;
    private String createdAt;
    private String updatedAt;
}
