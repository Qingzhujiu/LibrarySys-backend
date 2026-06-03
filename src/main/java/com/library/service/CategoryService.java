package com.library.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.library.common.BusinessException;
import com.library.dto.CategorySaveRequest;
import com.library.entity.Book;
import com.library.entity.BookCategory;
import com.library.mapper.BookCategoryMapper;
import com.library.mapper.BookMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CategoryService {

    private final BookCategoryMapper categoryMapper;
    private final BookMapper bookMapper;

    public List<BookCategory> listAll() {
        return categoryMapper.selectList(new LambdaQueryWrapper<BookCategory>()
                .orderByAsc(BookCategory::getSortOrder)
                .orderByAsc(BookCategory::getId));
    }

    public BookCategory create(CategorySaveRequest request) {
        if (!StringUtils.hasText(request.getName())) {
            throw new BusinessException("分类名称不能为空");
        }
        ensureNameUnique(request.getName(), null);
        BookCategory category = new BookCategory();
        category.setName(request.getName().trim());
        category.setSortOrder(request.getSortOrder() != null ? request.getSortOrder() : 0);
        category.setCreateTime(LocalDateTime.now());
        categoryMapper.insert(category);
        return category;
    }

    public BookCategory update(Long id, CategorySaveRequest request) {
        BookCategory category = getOrThrow(id);
        if (StringUtils.hasText(request.getName()) && !request.getName().equals(category.getName())) {
            ensureNameUnique(request.getName(), id);
            category.setName(request.getName().trim());
        }
        if (request.getSortOrder() != null) {
            category.setSortOrder(request.getSortOrder());
        }
        categoryMapper.updateById(category);
        return category;
    }

    public void delete(Long id) {
        getOrThrow(id);
        long count = bookMapper.selectCount(new LambdaQueryWrapper<Book>().eq(Book::getCategoryId, id));
        if (count > 0) {
            throw new BusinessException("该分类下仍有图书，无法删除");
        }
        categoryMapper.deleteById(id);
    }

    public BookCategory getByName(String name) {
        return categoryMapper.selectOne(new LambdaQueryWrapper<BookCategory>().eq(BookCategory::getName, name));
    }

    private BookCategory getOrThrow(Long id) {
        BookCategory category = categoryMapper.selectById(id);
        if (category == null) {
            throw new BusinessException("分类不存在");
        }
        return category;
    }

    private void ensureNameUnique(String name, Long excludeId) {
        LambdaQueryWrapper<BookCategory> wrapper = new LambdaQueryWrapper<BookCategory>()
                .eq(BookCategory::getName, name.trim());
        if (excludeId != null) {
            wrapper.ne(BookCategory::getId, excludeId);
        }
        if (categoryMapper.selectCount(wrapper) > 0) {
            throw new BusinessException("分类名称已存在");
        }
    }
}
