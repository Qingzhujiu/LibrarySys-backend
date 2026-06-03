package com.library.config;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.library.entity.SysUser;
import com.library.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Slf4j
@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private static final String ADMIN_USERNAME = "admin";
    private static final String ADMIN_PASSWORD = "admin123";
    private static final String ROLE_ADMIN = "ADMIN";

    private final SysUserMapper sysUserMapper;
    private final PasswordEncoder passwordEncoder;

    //实现CommandLineRunner接口,会在SpringBoot启动后执行run方法,用于初始化数据，给数据库加载管理员admin/admin123账号
    @Override
    public void run(String... args) {
        SysUser admin = sysUserMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, ADMIN_USERNAME));
        if (admin == null) {
            admin = new SysUser();
            admin.setUsername(ADMIN_USERNAME);
            admin.setPassword(passwordEncoder.encode(ADMIN_PASSWORD));
            admin.setRole(ROLE_ADMIN);
            admin.setEnabled(true);
            admin.setCreateTime(LocalDateTime.now());
            sysUserMapper.insert(admin);
            log.info("Default admin user created: {}/{}", ADMIN_USERNAME, ADMIN_PASSWORD);
        }
    }
}
