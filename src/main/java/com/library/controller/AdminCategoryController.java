package com.library.controller;

import com.library.common.Result;
import com.library.dto.CategorySaveRequest;
import com.library.entity.BookCategory;
import com.library.service.CategoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/categories")
@RequiredArgsConstructor
public class AdminCategoryController {

    private final CategoryService categoryService;

    @GetMapping
    public Result<List<BookCategory>> list() {
        return Result.success(categoryService.listAll());
    }

    @PostMapping
    public Result<BookCategory> create(@RequestBody CategorySaveRequest request) {
        return Result.success(categoryService.create(request));
    }

    @PutMapping("/{id}")
    public Result<BookCategory> update(@PathVariable Long id, @RequestBody CategorySaveRequest request) {
        return Result.success(categoryService.update(id, request));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        categoryService.delete(id);
        return Result.success();
    }
}
