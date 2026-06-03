package com.library.dto;

import lombok.Data;

@Data
public class DashboardVO {

    private Long totalBooks;
    private Long totalReaders;
    private Long activeBorrows;
    private Long overdueCount;
    private Long totalStock;
    private Long availableStock;
}
