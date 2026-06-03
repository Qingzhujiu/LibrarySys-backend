package com.library.dto;

import lombok.Data;

@Data
public class CategorySaveRequest {

    private String name;
    private Integer sortOrder;
}
