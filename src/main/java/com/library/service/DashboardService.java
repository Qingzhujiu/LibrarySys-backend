package com.library.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.library.dto.DashboardVO;
import com.library.entity.Book;
import com.library.entity.BorrowRecord;
import com.library.entity.SysUser;
import com.library.mapper.BookMapper;
import com.library.mapper.BorrowRecordMapper;
import com.library.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class DashboardService {

    private static final String STATUS_BORROWED = "BORROWED";
    private static final String ROLE_READER = "READER";

    private final BookMapper bookMapper;
    private final SysUserMapper sysUserMapper;
    private final BorrowRecordMapper borrowRecordMapper;

    public DashboardVO getDashboard() {
        DashboardVO vo = new DashboardVO();
        vo.setTotalBooks(bookMapper.selectCount(null));
        vo.setTotalReaders(sysUserMapper.selectCount(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getRole, ROLE_READER)));
        vo.setActiveBorrows(borrowRecordMapper.selectCount(new LambdaQueryWrapper<BorrowRecord>()
                .eq(BorrowRecord::getStatus, STATUS_BORROWED)));

        List<BorrowRecord> borrowedRecords = borrowRecordMapper.selectList(new LambdaQueryWrapper<BorrowRecord>()
                .eq(BorrowRecord::getStatus, STATUS_BORROWED));
        LocalDateTime now = LocalDateTime.now();
        long overdueCount = borrowedRecords.stream()
                .filter(r -> r.getDueTime() != null && r.getDueTime().isBefore(now))
                .count();
        vo.setOverdueCount(overdueCount);

        List<Book> books = bookMapper.selectList(null);
        long totalStock = books.stream().mapToLong(b -> b.getTotalStock() != null ? b.getTotalStock() : 0).sum();
        long availableStock = books.stream().mapToLong(b -> b.getAvailableStock() != null ? b.getAvailableStock() : 0).sum();
        vo.setTotalStock(totalStock);
        vo.setAvailableStock(availableStock);
        return vo;
    }
}
