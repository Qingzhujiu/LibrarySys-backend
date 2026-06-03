package com.library.dto;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class ImportResultVO {

    private int successCount;
    private int failCount;
    private List<ImportError> errors = new ArrayList<>();

    @Data
    public static class ImportError {
        private int row;
        private String message;

        public ImportError(int row, String message) {
            this.row = row;
            this.message = message;
        }
    }
}
