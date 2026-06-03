package com.library.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.library.common.BusinessException;
import com.library.dto.BookSaveRequest;
import com.library.entity.Book;
import com.library.entity.BookCategory;
import com.library.mapper.BookCategoryMapper;
import com.library.mapper.BookMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class BookService {

    private final BookMapper bookMapper;
    private final BookCategoryMapper categoryMapper;

    public Page<Book> page(int page, int size, String keyword, Long categoryId) {
        LambdaQueryWrapper<Book> wrapper = buildKeywordWrapper(keyword);
        if (categoryId != null) {
            wrapper.eq(Book::getCategoryId, categoryId);
        }
        wrapper.orderByDesc(Book::getCreateTime);
        Page<Book> result = bookMapper.selectPage(new Page<>(page, size), wrapper);
        fillCategoryNames(result.getRecords());
        return result;
    }

    public Page<Book> pageAvailable(int page, int size, String keyword, Long categoryId) {
        LambdaQueryWrapper<Book> wrapper = buildKeywordWrapper(keyword)
                .gt(Book::getAvailableStock, 0);
        if (categoryId != null) {
            wrapper.eq(Book::getCategoryId, categoryId);
        }
        wrapper.orderByDesc(Book::getCreateTime);
        Page<Book> result = bookMapper.selectPage(new Page<>(page, size), wrapper);
        fillCategoryNames(result.getRecords());
        return result;
    }

    public Book getById(Long id) {
        Book book = bookMapper.selectById(id);
        if (book == null) {
            throw new BusinessException("图书不存在");
        }
        fillCategoryName(book);
        return book;
    }

    public Book create(BookSaveRequest request) {
        Book book = fromRequest(request);
        book.setAvailableStock(request.getTotalStock());
        book.setCreateTime(LocalDateTime.now());
        bookMapper.insert(book);
        fillCategoryName(book);
        return book;
    }

    public Book update(Long id, BookSaveRequest request) {
        Book book = getById(id);
        int borrowed = book.getTotalStock() - book.getAvailableStock();
        if (request.getTotalStock() < borrowed) {
            throw new BusinessException("总库存不能小于已借出数量");
        }
        applyRequest(book, request);
        book.setAvailableStock(request.getTotalStock() - borrowed);
        bookMapper.updateById(book);
        fillCategoryName(book);
        return book;
    }

    public void delete(Long id) {
        Book book = bookMapper.selectById(id);
        if (book == null) {
            return;
        }
        if (!book.getAvailableStock().equals(book.getTotalStock())) {
            throw new BusinessException("存在未归还借阅记录，无法删除");
        }
        bookMapper.deleteById(id);
    }

    public BookCategory findOrCreateCategory(String name) {
        BookCategory existing = categoryMapper.selectOne(new LambdaQueryWrapper<BookCategory>()
                .eq(BookCategory::getName, name));
        if (existing != null) {
            return existing;
        }
        BookCategory category = new BookCategory();
        category.setName(name);
        category.setSortOrder(0);
        category.setCreateTime(LocalDateTime.now());
        categoryMapper.insert(category);
        return category;
    }

    private LambdaQueryWrapper<Book> buildKeywordWrapper(String keyword) {
        LambdaQueryWrapper<Book> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w.like(Book::getTitle, keyword)
                    .or().like(Book::getAuthor, keyword)
                    .or().like(Book::getIsbn, keyword));
        }
        return wrapper;
    }

    private Book fromRequest(BookSaveRequest request) {
        Book book = new Book();
        applyRequest(book, request);
        return book;
    }

    private void applyRequest(Book book, BookSaveRequest request) {
        book.setTitle(request.getTitle());
        book.setAuthor(request.getAuthor());
        book.setIsbn(request.getIsbn());
        book.setCategoryId(request.getCategoryId());
        book.setPublisher(request.getPublisher());
        book.setDescription(request.getDescription());
        book.setCoverUrl(request.getCoverUrl());
        book.setTotalStock(request.getTotalStock());
    }

    private void fillCategoryNames(List<Book> books) {
        if (books.isEmpty()) {
            return;
        }
        Set<Long> ids = books.stream().map(Book::getCategoryId).filter(id -> id != null).collect(Collectors.toSet());
        if (ids.isEmpty()) {
            return;
        }
        Map<Long, String> nameMap = categoryMapper.selectBatchIds(ids).stream()
                .collect(Collectors.toMap(BookCategory::getId, BookCategory::getName));
        books.forEach(b -> b.setCategoryName(nameMap.get(b.getCategoryId())));
    }

    private void fillCategoryName(Book book) {
        if (book.getCategoryId() != null) {
            BookCategory cat = categoryMapper.selectById(book.getCategoryId());
            if (cat != null) {
                book.setCategoryName(cat.getName());
            }
        }
    }
}
