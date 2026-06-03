package com.library.controller;

import com.library.common.Result;
import com.library.dto.BorrowRecordVO;
import com.library.dto.BorrowRequest;
import com.library.dto.ReturnRequest;
import com.library.service.BorrowService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/borrows")
@RequiredArgsConstructor
public class AdminBorrowController {

    private final BorrowService borrowService;

    @GetMapping
    public Result<?> page(@RequestParam(defaultValue = "1") int page,
                          @RequestParam(defaultValue = "10") int size,
                          @RequestParam(required = false) String status) {
        return Result.success(borrowService.pageAll(page, size, status));
    }

    @GetMapping("/{id}")
    public Result<BorrowRecordVO> getById(@PathVariable Long id) {
        return Result.success(borrowService.getById(id));
    }

    @PostMapping
    public Result<BorrowRecordVO> borrow(@Valid @RequestBody BorrowRequest request,
                                         @RequestParam Long userId) {
        return Result.success(borrowService.borrow(request.getBookId(), userId));
    }

    @PutMapping("/{id}/return")
    public Result<BorrowRecordVO> returnBook(@PathVariable Long id,
                                             @Valid @RequestBody ReturnRequest request) {
        return Result.success(borrowService.returnBook(id, request));
    }
}
