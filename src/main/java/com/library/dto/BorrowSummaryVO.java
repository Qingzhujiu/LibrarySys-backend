package com.library.dto;

import lombok.Data;

@Data
public class BorrowSummaryVO {

    private long activeCount;
    private long dueSoonCount;
    private long overdueCount;
    private String readerTypeName;
    private Integer maxBorrowCount;
    private Integer maxRenewCount;
    private Integer renewDays;
}
