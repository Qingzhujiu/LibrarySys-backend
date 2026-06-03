package com.library.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.library.common.BusinessException;
import com.library.dto.PasswordChangeRequest;
import com.library.dto.UserSaveRequest;
import com.library.entity.BorrowRecord;
import com.library.entity.ReaderType;
import com.library.entity.SysUser;
import com.library.mapper.BorrowRecordMapper;
import com.library.mapper.ReaderTypeMapper;
import com.library.mapper.SysUserMapper;
import com.library.util.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class UserService {

    private static final String ROLE_READER = "READER";

    private final SysUserMapper sysUserMapper;
    private final ReaderTypeMapper readerTypeMapper;
    private final BorrowRecordMapper borrowRecordMapper;
    private final PasswordEncoder passwordEncoder;

    public Page<SysUser> pageReaders(int page, int size, String keyword) {
        LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getRole, ROLE_READER)
                .orderByDesc(SysUser::getCreateTime);
        if (StringUtils.hasText(keyword)) {
            wrapper.like(SysUser::getUsername, keyword);
        }
        Page<SysUser> result = sysUserMapper.selectPage(new Page<>(page, size), wrapper);
        fillReaderTypeNames(result.getRecords());
        result.getRecords().forEach(this::clearPassword);
        return result;
    }

    public SysUser getReaderById(Long id) {
        SysUser user = getReaderOrThrow(id);
        fillReaderTypeName(user);
        clearPassword(user);
        return user;
    }

    public SysUser createReader(UserSaveRequest request) {
        if (!StringUtils.hasText(request.getPassword())) {
            throw new BusinessException("密码不能为空");
        }
        if (readerTypeMapper.selectById(request.getReaderTypeId()) == null) {
            throw new BusinessException("读者类型不存在");
        }
        ensureUsernameUnique(request.getUsername(), null);

        SysUser user = new SysUser();
        user.setUsername(request.getUsername());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setRole(ROLE_READER);
        user.setReaderTypeId(request.getReaderTypeId());
        user.setEnabled(request.getEnabled() != null ? request.getEnabled() : true);
        user.setCreateTime(LocalDateTime.now());
        sysUserMapper.insert(user);
        fillReaderTypeName(user);
        clearPassword(user);
        return user;
    }

    public SysUser updateReader(Long id, UserSaveRequest request) {
        SysUser user = getReaderOrThrow(id);
        if (StringUtils.hasText(request.getUsername()) && !request.getUsername().equals(user.getUsername())) {
            ensureUsernameUnique(request.getUsername(), id);
            user.setUsername(request.getUsername());
        }
        if (StringUtils.hasText(request.getPassword())) {
            user.setPassword(passwordEncoder.encode(request.getPassword()));
        }
        if (request.getReaderTypeId() != null) {
            if (readerTypeMapper.selectById(request.getReaderTypeId()) == null) {
                throw new BusinessException("读者类型不存在");
            }
            user.setReaderTypeId(request.getReaderTypeId());
        }
        if (request.getEnabled() != null) {
            user.setEnabled(request.getEnabled());
        }
        sysUserMapper.updateById(user);
        fillReaderTypeName(user);
        clearPassword(user);
        return user;
    }

    public void deleteReader(Long id) {
        getReaderOrThrow(id);
        long active = borrowRecordMapper.selectCount(new LambdaQueryWrapper<BorrowRecord>()
                .eq(BorrowRecord::getUserId, id)
                .eq(BorrowRecord::getStatus, BorrowService.STATUS_BORROWED));
        if (active > 0) {
            throw new BusinessException("该读者仍有在借图书，无法删除");
        }
        sysUserMapper.deleteById(id);
    }

    public void changePassword(PasswordChangeRequest request) {
        Long userId = SecurityUtils.getCurrentUserId();
        SysUser user = sysUserMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException("用户不存在");
        }
        if (!passwordEncoder.matches(request.getOldPassword(), user.getPassword())) {
            throw new BusinessException("原密码错误");
        }
        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        sysUserMapper.updateById(user);
    }

    private SysUser getReaderOrThrow(Long id) {
        SysUser user = sysUserMapper.selectById(id);
        if (user == null || !ROLE_READER.equals(user.getRole())) {
            throw new BusinessException("读者不存在");
        }
        return user;
    }

    private void ensureUsernameUnique(String username, Long excludeId) {
        LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, username);
        if (excludeId != null) {
            wrapper.ne(SysUser::getId, excludeId);
        }
        if (sysUserMapper.selectCount(wrapper) > 0) {
            throw new BusinessException("用户名已存在");
        }
    }

    private void fillReaderTypeNames(List<SysUser> users) {
        Set<Long> ids = users.stream().map(SysUser::getReaderTypeId).filter(id -> id != null).collect(Collectors.toSet());
        if (ids.isEmpty()) {
            return;
        }
        Map<Long, String> map = readerTypeMapper.selectBatchIds(ids).stream()
                .collect(Collectors.toMap(ReaderType::getId, ReaderType::getName));
        users.forEach(u -> u.setReaderTypeName(map.get(u.getReaderTypeId())));
    }

    private void fillReaderTypeName(SysUser user) {
        if (user.getReaderTypeId() != null) {
            ReaderType type = readerTypeMapper.selectById(user.getReaderTypeId());
            if (type != null) {
                user.setReaderTypeName(type.getName());
            }
        }
    }

    private void clearPassword(SysUser user) {
        user.setPassword(null);
    }
}
