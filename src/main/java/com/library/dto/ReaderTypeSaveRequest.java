package com.library.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ReaderTypeSaveRequest {

    @NotBlank(message = "类型名称不能为空")
    private String name;

    @NotBlank(message = "类型编码不能为空")
    private String code;

    @Min(1)
    private Integer maxBorrowCount;

    @Min(0)
    private Integer maxRenewCount;

    @Min(1)
    private Integer renewDays;

    @Min(1)
    private Integer borrowDays;

    private Integer sortOrder;
}
