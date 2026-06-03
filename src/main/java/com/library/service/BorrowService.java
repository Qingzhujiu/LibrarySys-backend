package com.library.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.library.common.BusinessException;
import com.library.config.LibraryProperties;
import com.library.dto.BorrowRecordVO;
import com.library.dto.BorrowSummaryVO;
import com.library.dto.ReturnRequest;
import com.library.entity.Book;
import com.library.entity.BorrowRecord;
import com.library.entity.ReaderType;
import com.library.entity.SysUser;
import com.library.mapper.BookMapper;
import com.library.mapper.BorrowRecordMapper;
import com.library.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class BorrowService {

    public static final String STATUS_BORROWED = "BORROWED";
    public static final String STATUS_RETURNED = "RETURNED";
    public static final String RETURN_NORMAL = "NORMAL";
    public static final String RETURN_DAMAGED = "DAMAGED";
    public static final String RETURN_LOST = "LOST";

    private final BorrowRecordMapper borrowRecordMapper;
    private final BookMapper bookMapper;
    private final SysUserMapper sysUserMapper;
    private final ReaderTypeService readerTypeService;
    private final LibraryProperties libraryProperties;

    @Transactional
    public BorrowRecordVO borrow(Long bookId, Long userId) {
        Book book = bookMapper.selectById(bookId);
        if (book == null) {
            throw new BusinessException("图书不存在");
        }
        if (book.getAvailableStock() == null || book.getAvailableStock() <= 0) {
            throw new BusinessException("图书库存不足");
        }

        SysUser user = sysUserMapper.selectById(userId);
        if (user == null || !Boolean.TRUE.equals(user.getEnabled())) {
            throw new BusinessException("用户不存在或已被禁用");
        }

        ReaderType type = readerTypeService.getByIdForUser(user);
        long activeCount = countActiveBorrows(userId);
        if (activeCount >= type.getMaxBorrowCount()) {
            throw new BusinessException("已达借阅上限（" + type.getMaxBorrowCount() + " 册）");
        }
        if (libraryProperties.isOverdueBlockBorrow() && hasOverdue(userId)) {
            throw new BusinessException("存在逾期未还图书，请先归还");
        }

        long duplicate = borrowRecordMapper.selectCount(new LambdaQueryWrapper<BorrowRecord>()
                .eq(BorrowRecord::getUserId, userId)
                .eq(BorrowRecord::getBookId, bookId)
                .eq(BorrowRecord::getStatus, STATUS_BORROWED));
        if (duplicate > 0) {
            throw new BusinessException("您已借阅该图书且尚未归还");
        }

        LocalDateTime now = LocalDateTime.now();
        BorrowRecord record = new BorrowRecord();
        record.setUserId(userId);
        record.setBookId(bookId);
        record.setBorrowTime(now);
        record.setDueTime(now.plusDays(type.getBorrowDays()));
        record.setStatus(STATUS_BORROWED);
        record.setRenewCount(0);
        borrowRecordMapper.insert(record);

        book.setAvailableStock(book.getAvailableStock() - 1);
        bookMapper.updateById(book);

        return toVO(record, user, book, type);
    }

    @Transactional
    public BorrowRecordVO returnBook(Long recordId, ReturnRequest request) {
        BorrowRecord record = getRecordOrThrow(recordId);
        if (!STATUS_BORROWED.equals(record.getStatus())) {
            throw new BusinessException("仅借阅中的记录可以归还");
        }

        String condition = request != null && StringUtils.hasText(request.getReturnCondition())
                ? request.getReturnCondition() : RETURN_NORMAL;
        validateReturnCondition(condition, request);

        Book book = bookMapper.selectById(record.getBookId());
        if (book != null) {
            applyReturnStock(book, condition);
            bookMapper.updateById(book);
        }

        record.setStatus(STATUS_RETURNED);
        record.setReturnTime(LocalDateTime.now());
        record.setReturnCondition(condition);
        record.setReturnRemark(request != null ? request.getReturnRemark() : null);
        borrowRecordMapper.updateById(record);

        return toVO(record);
    }

    @Transactional
    public BorrowRecordVO renew(Long recordId, Long userId) {
        BorrowRecord record = getRecordOrThrow(recordId);
        if (!Objects.equals(record.getUserId(), userId)) {
            throw new BusinessException("只能续借自己的借阅记录");
        }
        if (!STATUS_BORROWED.equals(record.getStatus())) {
            throw new BusinessException("仅借阅中的记录可以续借");
        }

        SysUser user = sysUserMapper.selectById(userId);
        ReaderType type = readerTypeService.getByIdForUser(user);
        int renewCount = record.getRenewCount() != null ? record.getRenewCount() : 0;
        if (renewCount >= type.getMaxRenewCount()) {
            throw new BusinessException("该书已达续借上限（" + type.getMaxRenewCount() + " 次）");
        }

        record.setDueTime(record.getDueTime().plusDays(type.getRenewDays()));
        record.setRenewCount(renewCount + 1);
        borrowRecordMapper.updateById(record);

        return toVO(record);
    }

    public Page<BorrowRecordVO> pageAll(int page, int size, String status) {
        return toVOPage(queryPage(null, page, size, status));
    }

    public Page<BorrowRecordVO> pageByUser(Long userId, int page, int size, String status) {
        return toVOPage(queryPage(userId, page, size, status));
    }

    public BorrowSummaryVO summaryForUser(Long userId) {
        SysUser user = sysUserMapper.selectById(userId);
        ReaderType type = readerTypeService.getByIdForUser(user);

        List<BorrowRecord> active = borrowRecordMapper.selectList(new LambdaQueryWrapper<BorrowRecord>()
                .eq(BorrowRecord::getUserId, userId)
                .eq(BorrowRecord::getStatus, STATUS_BORROWED));

        long overdueCount = active.stream().filter(r -> isOverdue(r, LocalDateTime.now())).count();
        long dueSoonCount = active.stream().filter(r -> isDueSoon(r, LocalDateTime.now())).count();

        BorrowSummaryVO summary = new BorrowSummaryVO();
        summary.setActiveCount(active.size());
        summary.setOverdueCount(overdueCount);
        summary.setDueSoonCount(dueSoonCount);
        summary.setReaderTypeName(type.getName());
        summary.setMaxBorrowCount(type.getMaxBorrowCount());
        summary.setMaxRenewCount(type.getMaxRenewCount());
        summary.setRenewDays(type.getRenewDays());
        return summary;
    }

    public BorrowRecordVO getById(Long id) {
        return toVO(getRecordOrThrow(id));
    }

    private Page<BorrowRecord> queryPage(Long userId, int page, int size, String status) {
        LambdaQueryWrapper<BorrowRecord> wrapper = new LambdaQueryWrapper<BorrowRecord>()
                .orderByDesc(BorrowRecord::getBorrowTime);
        if (userId != null) {
            wrapper.eq(BorrowRecord::getUserId, userId);
        }
        if (StringUtils.hasText(status)) {
            wrapper.eq(BorrowRecord::getStatus, status);
        }
        return borrowRecordMapper.selectPage(new Page<>(page, size), wrapper);
    }

    private long countActiveBorrows(Long userId) {
        return borrowRecordMapper.selectCount(new LambdaQueryWrapper<BorrowRecord>()
                .eq(BorrowRecord::getUserId, userId)
                .eq(BorrowRecord::getStatus, STATUS_BORROWED));
    }

    private boolean hasOverdue(Long userId) {
        LocalDateTime now = LocalDateTime.now();
        List<BorrowRecord> records = borrowRecordMapper.selectList(new LambdaQueryWrapper<BorrowRecord>()
                .eq(BorrowRecord::getUserId, userId)
                .eq(BorrowRecord::getStatus, STATUS_BORROWED));
        return records.stream().anyMatch(r -> isOverdue(r, now));
    }

    private void validateReturnCondition(String condition, ReturnRequest request) {
        if (!RETURN_NORMAL.equals(condition) && !RETURN_DAMAGED.equals(condition) && !RETURN_LOST.equals(condition)) {
            throw new BusinessException("无效的归还状态");
        }
        if ((RETURN_DAMAGED.equals(condition) || RETURN_LOST.equals(condition))
                && (request == null || !StringUtils.hasText(request.getReturnRemark()))) {
            throw new BusinessException("损坏或丢失归还须填写备注");
        }
    }

    private void applyReturnStock(Book book, String condition) {
        if (RETURN_NORMAL.equals(condition)) {
            book.setAvailableStock(book.getAvailableStock() + 1);
        } else {
            if (book.getTotalStock() <= 0) {
                throw new BusinessException("库存数据异常");
            }
            book.setTotalStock(book.getTotalStock() - 1);
        }
        if (book.getAvailableStock() > book.getTotalStock()) {
            throw new BusinessException("库存数据异常");
        }
    }

    private BorrowRecord getRecordOrThrow(Long id) {
        BorrowRecord record = borrowRecordMapper.selectById(id);
        if (record == null) {
            throw new BusinessException("借阅记录不存在");
        }
        return record;
    }

    private Page<BorrowRecordVO> toVOPage(Page<BorrowRecord> recordPage) {
        List<BorrowRecordVO> voList = toVOList(recordPage.getRecords());
        Page<BorrowRecordVO> voPage = new Page<>(recordPage.getCurrent(), recordPage.getSize(), recordPage.getTotal());
        voPage.setRecords(voList);
        return voPage;
    }

    private List<BorrowRecordVO> toVOList(List<BorrowRecord> records) {
        if (records.isEmpty()) {
            return List.of();
        }
        Set<Long> userIds = records.stream().map(BorrowRecord::getUserId).collect(Collectors.toSet());
        Set<Long> bookIds = records.stream().map(BorrowRecord::getBookId).collect(Collectors.toSet());

        Map<Long, SysUser> userMap = sysUserMapper.selectBatchIds(userIds).stream()
                .collect(Collectors.toMap(SysUser::getId, u -> u));
        Map<Long, Book> bookMap = bookMapper.selectBatchIds(bookIds).stream()
                .collect(Collectors.toMap(Book::getId, b -> b));

        return records.stream()
                .map(r -> {
                    SysUser user = userMap.get(r.getUserId());
                    ReaderType type = null;
                    if (user != null && user.getReaderTypeId() != null) {
                        type = readerTypeService.getById(user.getReaderTypeId());
                    }
                    return toVO(r, user, bookMap.get(r.getBookId()), type);
                })
                .collect(Collectors.toList());
    }

    private BorrowRecordVO toVO(BorrowRecord record) {
        SysUser user = sysUserMapper.selectById(record.getUserId());
        Book book = bookMapper.selectById(record.getBookId());
        ReaderType type = user != null && user.getReaderTypeId() != null
                ? readerTypeService.getById(user.getReaderTypeId()) : null;
        return toVO(record, user, book, type);
    }

    private BorrowRecordVO toVO(BorrowRecord record, SysUser user, Book book, ReaderType type) {
        LocalDateTime now = LocalDateTime.now();
        BorrowRecordVO vo = new BorrowRecordVO();
        vo.setId(record.getId());
        vo.setUserId(record.getUserId());
        vo.setUserName(user != null ? user.getUsername() : null);
        vo.setBookId(record.getBookId());
        vo.setBookTitle(book != null ? book.getTitle() : null);
        vo.setBookAuthor(book != null ? book.getAuthor() : null);
        vo.setBorrowTime(record.getBorrowTime());
        vo.setDueTime(record.getDueTime());
        vo.setReturnTime(record.getReturnTime());
        vo.setStatus(record.getStatus());
        vo.setRenewCount(record.getRenewCount() != null ? record.getRenewCount() : 0);
        vo.setReturnCondition(record.getReturnCondition());
        vo.setReturnRemark(record.getReturnRemark());

        if (type != null) {
            vo.setMaxRenewCount(type.getMaxRenewCount());
            vo.setRenewDays(type.getRenewDays());
        }

        boolean overdue = STATUS_BORROWED.equals(record.getStatus()) && isOverdue(record, now);
        vo.setOverdue(overdue);

        if (STATUS_BORROWED.equals(record.getStatus()) && record.getDueTime() != null) {
            int days = daysUntilDue(record.getDueTime(), now);
            vo.setDaysUntilDue(days);
            vo.setDueSoon(!overdue && days <= libraryProperties.getDueSoonDays());
        }

        return vo;
    }

    private boolean isOverdue(BorrowRecord record, LocalDateTime now) {
        return record.getDueTime() != null && record.getDueTime().isBefore(now);
    }

    private boolean isDueSoon(BorrowRecord record, LocalDateTime now) {
        if (isOverdue(record, now) || record.getDueTime() == null) {
            return false;
        }
        return daysUntilDue(record.getDueTime(), now) <= libraryProperties.getDueSoonDays();
    }

    private int daysUntilDue(LocalDateTime dueTime, LocalDateTime now) {
        LocalDate dueDate = dueTime.toLocalDate();
        LocalDate today = now.toLocalDate();
        return (int) ChronoUnit.DAYS.between(today, dueDate);
    }
}
