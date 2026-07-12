package com.printpadi.domain;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/** Persists {@link Sides} using its Django string value ("single"/"double"). */
@Converter
public class SidesConverter implements AttributeConverter<Sides, String> {
    @Override
    public String convertToDatabaseColumn(Sides attribute) {
        return attribute == null ? null : attribute.getValue();
    }

    @Override
    public Sides convertToEntityAttribute(String dbData) {
        return dbData == null ? null : Sides.fromValue(dbData);
    }
}
