package com.library.controller;

import com.library.common.Result;
import com.library.dto.BorrowSummaryVO;
import com.library.dto.PasswordChangeRequest;
import com.library.service.BorrowService;
import com.library.service.UserService;
import com.library.util.SecurityUtils;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/reader/profile")
@RequiredArgsConstructor
public class ReaderProfileController {

    private final BorrowService borrowService;
    private final UserService userService;

    @GetMapping
    public Result<BorrowSummaryVO> profile() {
        return Result.success(borrowService.summaryForUser(SecurityUtils.getCurrentUserId()));
    }

    @PutMapping("/password")
    public Result<Void> changePassword(@Valid @RequestBody PasswordChangeRequest request) {
        userService.changePassword(request);
        return Result.success();
    }
}
