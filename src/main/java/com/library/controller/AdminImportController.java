package com.library.controller;

import com.library.common.Result;
import com.library.dto.ImportResultVO;
import com.library.service.ImportService;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@RestController
@RequestMapping("/api/admin/import")
@RequiredArgsConstructor
public class AdminImportController {

    private final ImportService importService;

    @GetMapping("/books/template")
    public ResponseEntity<Resource> bookTemplate() throws IOException {
        return download(importService.bookTemplate(), "book_import_template.xlsx");
    }

    @GetMapping("/users/template")
    public ResponseEntity<Resource> userTemplate() throws IOException {
        return download(importService.userTemplate(), "user_import_template.xlsx");
    }

    @PostMapping("/books")
    public Result<ImportResultVO> importBooks(@RequestParam("file") MultipartFile file) throws IOException {
        return Result.success(importService.importBooks(file));
    }

    @PostMapping("/users")
    public Result<ImportResultVO> importUsers(@RequestParam("file") MultipartFile file) throws IOException {
        return Result.success(importService.importUsers(file));
    }

    private ResponseEntity<Resource> download(Resource resource, String filename) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=" + filename)
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(resource);
    }
}
