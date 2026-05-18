package io.github.tylee.kknowledgeapp.util;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import lombok.extern.slf4j.Slf4j;

import java.util.Arrays;

@Slf4j
@Converter
public class VectorConverter implements AttributeConverter<float[], String> {

    private static final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public String convertToDatabaseColumn(float[] attribute) {
        if (attribute == null) {
            return null;
        }
        // float[] -> String "[0.1, 0.2, ...]" 변환
        return Arrays.toString(attribute);
    }

    @Override
    public float[] convertToEntityAttribute(String dbData) {
        if (dbData == null || dbData.isBlank()) {
            return null;
        }
        try {
            // String "[0.1, 0.2, ...]" -> float[] 변환
            // JSON 파싱을 이용하면 안전하게 배열로 변환 가능
            return objectMapper.readValue(dbData, float[].class);
        } catch (JsonProcessingException e) {
            log.error("Vector conversion failed for data: {}", dbData, e);
            return new float[0];
        }
    }
}