package io.github.tylee.kknowledgeapp.config;

import io.github.tylee.kknowledgeapp.dto.DocumentEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.connection.stream.Consumer;
import org.springframework.data.redis.connection.stream.ObjectRecord;
import org.springframework.data.redis.connection.stream.ReadOffset;
import org.springframework.data.redis.connection.stream.StreamOffset;
import org.springframework.data.redis.stream.StreamMessageListenerContainer;
import org.springframework.data.redis.stream.Subscription;

import java.time.Duration;

@Configuration
@RequiredArgsConstructor
public class RedisStreamConfig {

    public static final String STREAM_KEY = "document-events";
    public static final String GROUP_NAME = "document-group";

    @Bean
    public StreamMessageListenerContainer<String, ObjectRecord<String, DocumentEvent>> streamMessageListenerContainer(
            RedisConnectionFactory connectionFactory,
            io.github.tylee.kknowledgeapp.stream.DocumentConsumer documentConsumer) {

        // 1. 그룹 자동 생성 로직 추가 (중요!)
        try {
            // Stream 키가 없으면 만들고(true), 그룹을 생성합니다.
            connectionFactory.getConnection()
                    .streamCommands()
                    .xGroupCreate(STREAM_KEY.getBytes(), GROUP_NAME, ReadOffset.latest(), true);
        } catch (Exception e) {
            // 그룹이 이미 존재하면 'BUSYGROUP' 에러가 발생하는데, 이는 정상이므로 무시합니다.
            if (!e.getMessage().contains("BUSYGROUP")) {
                System.out.println("Redis Stream Group 초기화 중 메시지: " + e.getMessage());
            }
        }

        // 2. 리스너 컨테이너 설정
        StreamMessageListenerContainer.StreamMessageListenerContainerOptions<String, ObjectRecord<String, DocumentEvent>> options =
                StreamMessageListenerContainer.StreamMessageListenerContainerOptions.builder()
                        .pollTimeout(Duration.ofSeconds(1))
                        .targetType(DocumentEvent.class)
                        .build();

        StreamMessageListenerContainer<String, ObjectRecord<String, DocumentEvent>> container =
                StreamMessageListenerContainer.create(connectionFactory, options);

        // 3. Consumer Group을 통해 메시지 수신 시작
        Subscription subscription = container.receive(
                Consumer.from(GROUP_NAME, "worker-1"),
                StreamOffset.create(STREAM_KEY, ReadOffset.lastConsumed()),
                documentConsumer
        );

        container.start();
        return container;
    }
}