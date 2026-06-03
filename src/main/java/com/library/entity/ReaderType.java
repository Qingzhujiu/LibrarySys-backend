package com.library.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("reader_type")
public class ReaderType {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String name;
    private String code;
    private Integer maxBorrowCount;
    private Integer maxRenewCount;
    private Integer renewDays;
    private Integer borrowDays;
    private Integer sortOrder;
    private LocalDateTime createTime;
}
