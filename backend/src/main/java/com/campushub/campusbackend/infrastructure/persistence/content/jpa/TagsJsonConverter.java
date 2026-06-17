package com.campushub.campusbackend.infrastructure.persistence.content.jpa;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import java.util.Collections;
import java.util.List;

/**
 * 标签 JSON 转换器。
 */
@Converter
public class TagsJsonConverter implements AttributeConverter<List<String>, String> {
    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final TypeReference<List<String>> LIST_TYPE = new TypeReference<>() { };

    /**
     * 将标签列表转换为 JSON 字符串存入数据库。
     *
     * @param attribute 标签列表
     * @return JSON 字符串
     */
    @Override
    public String convertToDatabaseColumn(List<String> attribute) {
        try {
            if (attribute == null || attribute.isEmpty()) {
                return "[]";
            }
            return MAPPER.writeValueAsString(attribute);
        } catch (Exception ex) {
            throw new IllegalStateException("failed to serialize tags", ex);
        }
    }

    /**
     * 将数据库中的 JSON 字符串转换为标签列表。
     *
     * @param dbData 数据库中的 JSON 字符串
     * @return 标签列表
     */
    @Override
    public List<String> convertToEntityAttribute(String dbData) {
        try {
            if (dbData == null || dbData.isBlank()) {
                return Collections.emptyList();
            }
            return MAPPER.readValue(dbData, LIST_TYPE);
        } catch (Exception ex) {
            throw new IllegalStateException("failed to deserialize tags", ex);
        }
    }
}

