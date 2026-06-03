package com.library.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.library.common.BusinessException;
import com.library.dto.ReaderTypeSaveRequest;
import com.library.entity.ReaderType;
import com.library.entity.SysUser;
import com.library.mapper.ReaderTypeMapper;
import com.library.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ReaderTypeService {

    private final ReaderTypeMapper readerTypeMapper;
    private final SysUserMapper sysUserMapper;

    public List<ReaderType> listAll() {
        return readerTypeMapper.selectList(new LambdaQueryWrapper<ReaderType>()
                .orderByAsc(ReaderType::getSortOrder)
                .orderByAsc(ReaderType::getId));
    }

    public ReaderType getById(Long id) {
        ReaderType type = readerTypeMapper.selectById(id);
        if (type == null) {
            throw new BusinessException("读者类型不存在");
        }
        return type;
    }

    public ReaderType getByIdForUser(SysUser user) {
        if (user.getReaderTypeId() == null) {
            throw new BusinessException("读者未设置类型");
        }
        return getById(user.getReaderTypeId());
    }

    public ReaderType create(ReaderTypeSaveRequest request) {
        ensureCodeUnique(request.getCode(), null);
        ReaderType type = fromRequest(request);
        type.setCreateTime(LocalDateTime.now());
        readerTypeMapper.insert(type);
        return type;
    }

    public ReaderType update(Long id, ReaderTypeSaveRequest request) {
        ReaderType type = getById(id);
        if (StringUtils.hasText(request.getCode()) && !request.getCode().equals(type.getCode())) {
            ensureCodeUnique(request.getCode(), id);
            type.setCode(request.getCode());
        }
        if (StringUtils.hasText(request.getName())) {
            type.setName(request.getName());
        }
        if (request.getMaxBorrowCount() != null) {
            type.setMaxBorrowCount(request.getMaxBorrowCount());
        }
        if (request.getMaxRenewCount() != null) {
            type.setMaxRenewCount(request.getMaxRenewCount());
        }
        if (request.getRenewDays() != null) {
            type.setRenewDays(request.getRenewDays());
        }
        if (request.getBorrowDays() != null) {
            type.setBorrowDays(request.getBorrowDays());
        }
        if (request.getSortOrder() != null) {
            type.setSortOrder(request.getSortOrder());
        }
        readerTypeMapper.updateById(type);
        return type;
    }

    public void delete(Long id) {
        getById(id);
        long count = sysUserMapper.selectCount(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getReaderTypeId, id));
        if (count > 0) {
            throw new BusinessException("该类型下仍有读者，无法删除");
        }
        readerTypeMapper.deleteById(id);
    }

    private ReaderType fromRequest(ReaderTypeSaveRequest request) {
        ReaderType type = new ReaderType();
        type.setName(request.getName());
        type.setCode(request.getCode());
        type.setMaxBorrowCount(request.getMaxBorrowCount());
        type.setMaxRenewCount(request.getMaxRenewCount());
        type.setRenewDays(request.getRenewDays());
        type.setBorrowDays(request.getBorrowDays());
        type.setSortOrder(request.getSortOrder() != null ? request.getSortOrder() : 0);
        return type;
    }

    private void ensureCodeUnique(String code, Long excludeId) {
        LambdaQueryWrapper<ReaderType> wrapper = new LambdaQueryWrapper<ReaderType>()
                .eq(ReaderType::getCode, code);
        if (excludeId != null) {
            wrapper.ne(ReaderType::getId, excludeId);
        }
        if (readerTypeMapper.selectCount(wrapper) > 0) {
            throw new BusinessException("类型编码已存在");
        }
    }
}
