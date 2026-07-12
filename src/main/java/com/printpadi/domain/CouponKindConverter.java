package com.printpadi.domain;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/** Persists {@link CouponKind} using its Django string value ("percent"/"fixed"). */
@Converter
public class CouponKindConverter implements AttributeConverter<CouponKind, String> {
    @Override
    public String convertToDatabaseColumn(CouponKind attribute) {
        return attribute == null ? null : attribute.getValue();
    }

    @Override
    public CouponKind convertToEntityAttribute(String dbData) {
        return dbData == null ? null : CouponKind.fromValue(dbData);
    }
}
