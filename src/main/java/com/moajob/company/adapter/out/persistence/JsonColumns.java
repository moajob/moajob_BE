package com.moajob.company.adapter.out.persistence;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.moajob.company.domain.CompanyOverview.TopSkill;
import com.moajob.company.domain.CompanyPlan;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import java.util.List;

/** 목록·계획 본문은 안쪽으로 검색할 일이 없어 JSON 문자열 한 칸에 저장한다. */
final class JsonColumns {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private JsonColumns() {
    }

    private abstract static class Json<T> implements AttributeConverter<T, String> {

        private final TypeReference<T> type;
        private final T empty;

        Json(TypeReference<T> type, T empty) {
            this.type = type;
            this.empty = empty;
        }

        @Override
        public String convertToDatabaseColumn(T value) {
            try {
                return MAPPER.writeValueAsString(value == null ? empty : value);
            } catch (JsonProcessingException e) {
                throw new IllegalStateException("failed to write json column", e);
            }
        }

        @Override
        public T convertToEntityAttribute(String column) {
            if (column == null || column.isBlank()) {
                return empty;
            }
            try {
                return MAPPER.readValue(column, type);
            } catch (JsonProcessingException e) {
                throw new IllegalStateException("failed to read json column", e);
            }
        }
    }

    @Converter
    static class StringList extends Json<List<String>> {
        StringList() {
            super(new TypeReference<>() {
            }, List.of());
        }
    }

    @Converter
    static class TopSkillList extends Json<List<TopSkill>> {
        TopSkillList() {
            super(new TypeReference<>() {
            }, List.of());
        }
    }

    @Converter
    static class PlanBody extends Json<CompanyPlan.Plan> {
        PlanBody() {
            super(new TypeReference<>() {
            }, new CompanyPlan.Plan(null, null, null, null, null, null));
        }
    }
}
