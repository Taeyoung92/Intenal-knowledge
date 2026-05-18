package io.github.tylee.kknowledgeapp.stream;

import io.github.tylee.kknowledgeapp.config.RedisStreamConfig;
import io.github.tylee.kknowledgeapp.dto.DocumentEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.connection.stream.ObjectRecord;
import org.springframework.data.redis.connection.stream.StreamRecords;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class DocumentProducer {

    private final RedisTemplate<String, String> redisTemplate;

    public void sendEvent(DocumentEvent event) {
        log.info("이벤트 발행: {}", event);

        ObjectRecord<String, DocumentEvent> record = StreamRecords.newRecord()
                .in(RedisStreamConfig.STREAM_KEY)
                .ofObject(event);

        this.redisTemplate.opsForStream().add(record);
    }
}