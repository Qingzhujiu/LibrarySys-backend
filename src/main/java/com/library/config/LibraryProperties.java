package com.library.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "library")
public class LibraryProperties {

    private boolean overdueBlockBorrow = true;
    private int dueSoonDays = 7;
    private int importMaxRows = 2000;
}
