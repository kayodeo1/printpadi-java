package com.printpadi.domain;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

import java.util.ArrayList;
import java.util.List;

/**
 * Persists a list of 1-based page numbers as a JSON array string, mirroring
 * Django's {@code JSONField(default=list)} for {@code PrintJob.color_pages}.
 * Kept deliberately simple (no external JSON lib) since the payload is a flat
 * list of integers.
 */
@Converter
public class IntListConverter implements AttributeConverter<List<Integer>, String> {
    @Override
    public String convertToDatabaseColumn(List<Integer> attribute) {
        List<Integer> list = attribute == null ? List.of() : attribute;
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) {
                sb.append(", ");
            }
            sb.append(list.get(i));
        }
        return sb.append("]").toString();
    }

    @Override
    public List<Integer> convertToEntityAttribute(String dbData) {
        List<Integer> out = new ArrayList<>();
        if (dbData == null) {
            return out;
        }
        String trimmed = dbData.trim();
        if (trimmed.startsWith("[")) {
            trimmed = trimmed.substring(1);
        }
        if (trimmed.endsWith("]")) {
            trimmed = trimmed.substring(0, trimmed.length() - 1);
        }
        trimmed = trimmed.trim();
        if (trimmed.isEmpty()) {
            return out;
        }
        for (String part : trimmed.split(",")) {
            String p = part.trim();
            if (!p.isEmpty()) {
                out.add(Integer.valueOf(p));
            }
        }
        return out;
    }
}
