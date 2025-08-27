package com.picture.picturebacked.config;

import lombok.Data;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@Data
public class DouBaoConfig {
    @Value("${douBaoApk.apiKey}")
    private String apiKey;
}
