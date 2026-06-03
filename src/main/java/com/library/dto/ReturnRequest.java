package com.library.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ReturnRequest {

    @NotBlank(message = "归还状态不能为空")
    private String returnCondition;

    private String returnRemark;
}
