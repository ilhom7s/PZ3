package com.iconvert.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaConfig {
    @Value("${app.kafka.topics.convert-request-topic}")
    private String convertFileTopicName;
    @Value("${app.kafka.topics.convert-success-topic}")
    private String convertSuccessTopicName;
    @Value("${app.kafka.partitions}")
    private int partitions;
    @Value("${app.kafka.replicas}")
    private int replicas;

    @Bean
    public NewTopic fileToConvert(){
        return TopicBuilder.name(convertFileTopicName)
                .partitions(partitions)
                .replicas(replicas)
                .build();
    }
    @Bean
    public NewTopic fileConvertedListen(){
        return TopicBuilder.name(convertSuccessTopicName)
                .partitions(partitions)
                .replicas(replicas)
                .build();
    }
}
