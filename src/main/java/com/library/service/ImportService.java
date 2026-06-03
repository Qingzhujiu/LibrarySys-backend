package com.library.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.library.common.BusinessException;
import com.library.config.LibraryProperties;
import com.library.dto.ImportResultVO;
import com.library.entity.Book;
import com.library.entity.BookCategory;
import com.library.entity.ReaderType;
import com.library.entity.SysUser;
import com.library.mapper.BookMapper;
import com.library.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class ImportService {

    private static final String ROLE_READER = "READER";

    private final BookService bookService;
    private final BookMapper bookMapper;
    private final SysUserMapper sysUserMapper;
    private final CategoryService categoryService;
    private final ReaderTypeService readerTypeService;
    private final PasswordEncoder passwordEncoder;
    private final LibraryProperties libraryProperties;

    public Resource bookTemplate() throws IOException {
        try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet("图书");
            Row header = sheet.createRow(0);
            String[] cols = {"书名*", "作者*", "ISBN", "分类名称", "库存*"};
            for (int i = 0; i < cols.length; i++) {
                header.createCell(i).setCellValue(cols[i]);
            }
            wb.write(out);
            return new ByteArrayResource(out.toByteArray());
        }
    }

    public Resource userTemplate() throws IOException {
        try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet("读者");
            Row header = sheet.createRow(0);
            String[] cols = {"用户名*", "密码*", "读者类型*", "是否启用(是/否)"};
            for (int i = 0; i < cols.length; i++) {
                header.createCell(i).setCellValue(cols[i]);
            }
            wb.write(out);
            return new ByteArrayResource(out.toByteArray());
        }
    }

    public ImportResultVO importBooks(MultipartFile file) throws IOException {
        ImportResultVO result = new ImportResultVO();
        try (Workbook wb = WorkbookFactory.create(file.getInputStream())) {
            Sheet sheet = wb.getSheetAt(0);
            int lastRow = sheet.getLastRowNum();
            if (lastRow > libraryProperties.getImportMaxRows()) {
                throw new BusinessException("单次导入不能超过 " + libraryProperties.getImportMaxRows() + " 行");
            }
            for (int i = 1; i <= lastRow; i++) {
                Row row = sheet.getRow(i);
                if (row == null || isEmptyRow(row, 5)) {
                    continue;
                }
                try {
                    importBookRow(row);
                    result.setSuccessCount(result.getSuccessCount() + 1);
                } catch (Exception e) {
                    result.setFailCount(result.getFailCount() + 1);
                    result.getErrors().add(new ImportResultVO.ImportError(i + 1, e.getMessage()));
                }
            }
        }
        return result;
    }

    public ImportResultVO importUsers(MultipartFile file) throws IOException {
        ImportResultVO result = new ImportResultVO();
        try (Workbook wb = WorkbookFactory.create(file.getInputStream())) {
            Sheet sheet = wb.getSheetAt(0);
            int lastRow = sheet.getLastRowNum();
            if (lastRow > libraryProperties.getImportMaxRows()) {
                throw new BusinessException("单次导入不能超过 " + libraryProperties.getImportMaxRows() + " 行");
            }
            for (int i = 1; i <= lastRow; i++) {
                Row row = sheet.getRow(i);
                if (row == null || isEmptyRow(row, 4)) {
                    continue;
                }
                try {
                    importUserRow(row);
                    result.setSuccessCount(result.getSuccessCount() + 1);
                } catch (Exception e) {
                    result.setFailCount(result.getFailCount() + 1);
                    result.getErrors().add(new ImportResultVO.ImportError(i + 1, e.getMessage()));
                }
            }
        }
        return result;
    }

    private void importBookRow(Row row) {
        String title = cellStr(row, 0);
        String author = cellStr(row, 1);
        if (!StringUtils.hasText(title) || !StringUtils.hasText(author)) {
            throw new BusinessException("书名和作者不能为空");
        }
        String isbn = cellStr(row, 2);
        String categoryName = cellStr(row, 3);
        Integer stock = cellInt(row, 4);
        if (stock == null || stock < 0) {
            throw new BusinessException("库存无效");
        }

        Long categoryId = null;
        if (StringUtils.hasText(categoryName)) {
            categoryId = bookService.findOrCreateCategory(categoryName.trim()).getId();
        }

        Book book = new Book();
        book.setTitle(title.trim());
        book.setAuthor(author.trim());
        book.setIsbn(isbn);
        book.setCategoryId(categoryId);
        book.setTotalStock(stock);
        book.setAvailableStock(stock);
        book.setCreateTime(LocalDateTime.now());
        bookMapper.insert(book);
    }

    private void importUserRow(Row row) {
        String username = cellStr(row, 0);
        String password = cellStr(row, 1);
        String typeName = cellStr(row, 2);
        String enabledStr = cellStr(row, 3);

        if (!StringUtils.hasText(username) || !StringUtils.hasText(password) || !StringUtils.hasText(typeName)) {
            throw new BusinessException("用户名、密码和读者类型不能为空");
        }

        long exists = sysUserMapper.selectCount(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, username.trim()));
        if (exists > 0) {
            throw new BusinessException("用户名已存在");
        }

        ReaderType type = readerTypeService.listAll().stream()
                .filter(t -> t.getName().equals(typeName.trim()))
                .findFirst()
                .orElseThrow(() -> new BusinessException("读者类型不存在: " + typeName));

        boolean enabled = !"否".equals(enabledStr != null ? enabledStr.trim() : "是");

        SysUser user = new SysUser();
        user.setUsername(username.trim());
        user.setPassword(passwordEncoder.encode(password));
        user.setRole(ROLE_READER);
        user.setReaderTypeId(type.getId());
        user.setEnabled(enabled);
        user.setCreateTime(LocalDateTime.now());
        sysUserMapper.insert(user);
    }

    private boolean isEmptyRow(Row row, int cols) {
        for (int i = 0; i < cols; i++) {
            if (StringUtils.hasText(cellStr(row, i))) {
                return false;
            }
        }
        return true;
    }

    private String cellStr(Row row, int idx) {
        Cell cell = row.getCell(idx);
        if (cell == null) {
            return null;
        }
        if (cell.getCellType() == CellType.NUMERIC) {
            return String.valueOf((long) cell.getNumericCellValue());
        }
        return cell.getCellType() == CellType.STRING ? cell.getStringCellValue().trim() : null;
    }

    private Integer cellInt(Row row, int idx) {
        Cell cell = row.getCell(idx);
        if (cell == null) {
            return null;
        }
        if (cell.getCellType() == CellType.NUMERIC) {
            return (int) cell.getNumericCellValue();
        }
        String s = cellStr(row, idx);
        return s != null ? Integer.parseInt(s) : null;
    }
}
