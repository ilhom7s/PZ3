package com.iconvert.constants;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.util.Set;

public class ConstantValues {
    public static final Set<String> SUPPORTED_TYPE = Set.of("text/plain", "image/jpeg", "image/png");
    public static final int MAX_RETRY_COUNT = 5;
    public static final Pageable PAGEABLE = PageRequest.of(0,50);
    public static final String STRING_SLASH = "/";
    public static final String DEFAULT_NAME = "default";
    public static final int KAFKA_TIME_OUT_SECONDS = 5;
}
