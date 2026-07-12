package com.printpadi.domain;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/** Persists {@link PaperSize} using its Django string value ("a4"/"a3"). */
@Converter
public class PaperSizeConverter implements AttributeConverter<PaperSize, String> {
    @Override
    public String convertToDatabaseColumn(PaperSize attribute) {
        return attribute == null ? null : attribute.getValue();
    }

    @Override
    public PaperSize convertToEntityAttribute(String dbData) {
        return dbData == null ? null : PaperSize.fromValue(dbData);
    }
}
