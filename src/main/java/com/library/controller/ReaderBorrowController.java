package com.library.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.library.common.Result;
import com.library.dto.BorrowRecordVO;
import com.library.dto.BorrowRequest;
import com.library.dto.BorrowSummaryVO;
import com.library.service.BorrowService;
import com.library.util.SecurityUtils;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/reader/borrows")
@RequiredArgsConstructor
public class ReaderBorrowController {

    private final BorrowService borrowService;

    @GetMapping
    public Result<Page<BorrowRecordVO>> page(@RequestParam(defaultValue = "1") int page,
                                             @RequestParam(defaultValue = "10") int size,
                                             @RequestParam(required = false) String status) {
        Long userId = SecurityUtils.getCurrentUserId();
        return Result.success(borrowService.pageByUser(userId, page, size, status));
    }

    @GetMapping("/summary")
    public Result<BorrowSummaryVO> summary() {
        return Result.success(borrowService.summaryForUser(SecurityUtils.getCurrentUserId()));
    }

    @GetMapping("/{id}")
    public Result<BorrowRecordVO> getById(@PathVariable Long id) {
        BorrowRecordVO vo = borrowService.getById(id);
        if (!vo.getUserId().equals(SecurityUtils.getCurrentUserId())) {
            return Result.error(403, "无权查看该借阅记录");
        }
        return Result.success(vo);
    }

    @PostMapping
    public Result<BorrowRecordVO> borrow(@Valid @RequestBody BorrowRequest request) {
        return Result.success(borrowService.borrow(request.getBookId(), SecurityUtils.getCurrentUserId()));
    }

    @PutMapping("/{id}/return")
    public Result<BorrowRecordVO> returnBook(@PathVariable Long id) {
        BorrowRecordVO vo = borrowService.getById(id);
        if (!vo.getUserId().equals(SecurityUtils.getCurrentUserId())) {
            return Result.error(403, "无权归还该借阅记录");
        }
        return Result.success(borrowService.returnBook(id, null));
    }

    @PutMapping("/{id}/renew")
    public Result<BorrowRecordVO> renew(@PathVariable Long id) {
        return Result.success(borrowService.renew(id, SecurityUtils.getCurrentUserId()));
    }
}
