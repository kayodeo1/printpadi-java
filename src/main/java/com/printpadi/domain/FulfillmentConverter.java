package com.printpadi.domain;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/** Persists {@link Fulfillment} using its Django string value ("pickup"/"delivery"). */
@Converter
public class FulfillmentConverter implements AttributeConverter<Fulfillment, String> {
    @Override
    public String convertToDatabaseColumn(Fulfillment attribute) {
        return attribute == null ? null : attribute.getValue();
    }

    @Override
    public Fulfillment convertToEntityAttribute(String dbData) {
        return dbData == null ? null : Fulfillment.fromValue(dbData);
    }
}
