package com.library.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class UserSaveRequest {

    @NotBlank(message = "用户名不能为空")
    private String username;

    private String password;

    @NotNull(message = "读者类型不能为空")
    private Long readerTypeId;

    private Boolean enabled;
}
