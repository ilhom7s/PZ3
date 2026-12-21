package com.iconvert.constants;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

public class SchedulerContants {
    public static final int MAX_RETRY_COUNT = 5;
    public static final int KAFKA_TIME_OUT_SECONDS = 5;
    public static final Pageable PAGEABLE = PageRequest.of(0,50);
}
