package com.moajob.resume.adapter.out.persistence;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.moajob.resume.domain.ResumeTailoring.ResumeChange;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import java.util.List;

/** AI 결과의 목록 값들을 JSON 문자열 한 칸에 저장한다. 목록 안으로 검색할 일이 없어 별도 테이블을 두지 않는다. */
final class JsonColumnConverters {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private JsonColumnConverters() {
    }

    private static String write(Object value) {
        try {
            return MAPPER.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("failed to write json column", e);
        }
    }

    private static <T> List<T> read(String column, TypeReference<List<T>> type) {
        if (column == null || column.isBlank()) {
            return List.of();
        }
        try {
            return MAPPER.readValue(column, type);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("failed to read json column", e);
        }
    }

    @Converter
    static class StringList implements AttributeConverter<List<String>, String> {

        private static final TypeReference<List<String>> TYPE = new TypeReference<>() {
        };

        @Override
        public String convertToDatabaseColumn(List<String> values) {
            return write(values == null ? List.of() : values);
        }

        @Override
        public List<String> convertToEntityAttribute(String column) {
            return read(column, TYPE);
        }
    }

    @Converter
    static class ChangeList implements AttributeConverter<List<ResumeChange>, String> {

        private static final TypeReference<List<ResumeChange>> TYPE = new TypeReference<>() {
        };

        @Override
        public String convertToDatabaseColumn(List<ResumeChange> values) {
            return write(values == null ? List.of() : values);
        }

        @Override
        public List<ResumeChange> convertToEntityAttribute(String column) {
            return read(column, TYPE);
        }
    }
}
