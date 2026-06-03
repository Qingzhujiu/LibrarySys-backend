package com.library.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class BorrowRecordVO {

    private Long id;
    private Long userId;
    private String userName;
    private Long bookId;
    private String bookTitle;
    private String bookAuthor;
    private LocalDateTime borrowTime;
    private LocalDateTime dueTime;
    private LocalDateTime returnTime;
    private String status;
    private Integer renewCount;
    private Integer maxRenewCount;
    private Integer renewDays;
    private String returnCondition;
    private String returnRemark;
    private Boolean overdue;
    private Boolean dueSoon;
    private Integer daysUntilDue;
}
