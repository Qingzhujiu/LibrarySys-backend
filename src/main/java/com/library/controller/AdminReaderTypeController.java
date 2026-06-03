package com.library.controller;

import com.library.common.Result;
import com.library.dto.ReaderTypeSaveRequest;
import com.library.entity.ReaderType;
import com.library.service.ReaderTypeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/reader-types")
@RequiredArgsConstructor
public class AdminReaderTypeController {

    private final ReaderTypeService readerTypeService;

    @GetMapping
    public Result<List<ReaderType>> list() {
        return Result.success(readerTypeService.listAll());
    }

    @PostMapping
    public Result<ReaderType> create(@Valid @RequestBody ReaderTypeSaveRequest request) {
        return Result.success(readerTypeService.create(request));
    }

    @PutMapping("/{id}")
    public Result<ReaderType> update(@PathVariable Long id, @Valid @RequestBody ReaderTypeSaveRequest request) {
        return Result.success(readerTypeService.update(id, request));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        readerTypeService.delete(id);
        return Result.success();
    }
}
