package com.library.controller;

import com.library.common.Result;
import com.library.entity.BookCategory;
import com.library.service.CategoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/reader/categories")
@RequiredArgsConstructor
public class ReaderCategoryController {

    private final CategoryService categoryService;

    @GetMapping
    public Result<List<BookCategory>> list() {
        return Result.success(categoryService.listAll());
    }
}
