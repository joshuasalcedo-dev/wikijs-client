package io.joshuasalcedo.spring.wikijs.graphql;

import graphql.GraphQLContext;
import graphql.execution.CoercedVariables;
import graphql.language.ArrayValue;
import graphql.language.BooleanValue;
import graphql.language.EnumValue;
import graphql.language.FloatValue;
import graphql.language.IntValue;
import graphql.language.ObjectValue;
import graphql.language.StringValue;
import graphql.language.Value;
import graphql.language.VariableReference;
import graphql.schema.Coercing;
import graphql.schema.CoercingParseLiteralException;
import graphql.schema.CoercingParseValueException;
import graphql.schema.CoercingSerializeException;
import graphql.schema.GraphQLScalarType;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Their names start with Wiki, so that they cannot clash with scalars of the application. */
final class WikiGraphQlScalars {

    /** An Int of GraphQL ends at two billion, less than the size of a large file. */
    static final GraphQLScalarType LONG = GraphQLScalarType.newScalar().name("WikiLong")
            .description("A whole number of up to 64 bits.").coercing(new Coercing<Long, Long>() {

                @Override
                public Long serialize(Object value, GraphQLContext context, Locale locale) {
                    if (value instanceof Number number) {
                        return number.longValue();
                    }
                    throw new CoercingSerializeException("Not a number: " + value);
                }

                @Override
                public Long parseValue(Object value, GraphQLContext context, Locale locale) {
                    try {
                        return new BigDecimal(value.toString()).longValueExact();
                    } catch (ArithmeticException | NumberFormatException e) {
                        throw new CoercingParseValueException("Not a whole number: " + value);
                    }
                }

                @Override
                public Long parseLiteral(
                        Value<?> value, CoercedVariables variables, GraphQLContext context, Locale locale) {
                    if (value instanceof IntValue number && number.getValue().bitLength() < Long.SIZE) {
                        return number.getValue().longValue();
                    }
                    throw new CoercingParseLiteralException("Not a whole number");
                }
            }).build();

    static final GraphQLScalarType JSON = GraphQLScalarType.newScalar().name("WikiJson")
            .description("Any JSON value, where the API has no fixed fields.").coercing(new Coercing<Object, Object>() {

                @Override
                public Object serialize(Object value, GraphQLContext context, Locale locale) {
                    return value;
                }

                @Override
                public Object parseValue(Object value, GraphQLContext context, Locale locale) {
                    return value;
                }

                @Override
                public Object parseLiteral(
                        Value<?> value, CoercedVariables variables, GraphQLContext context, Locale locale) {
                    return literal(value, variables);
                }
            }).build();

    private WikiGraphQlScalars() {
    }

    private static Object literal(Value<?> value, CoercedVariables variables) {
        return switch (value) {
            case StringValue text -> text.getValue();
            case BooleanValue bool -> bool.isValue();
            case IntValue number -> number(number.getValue());
            case FloatValue number -> number.getValue();
            case EnumValue constant -> constant.getName();
            case VariableReference variable -> variables.get(variable.getName());
            case ArrayValue array -> {
                List<Object> items = new ArrayList<>();
                array.getValues().forEach(item -> items.add(literal(item, variables)));
                yield items;
            }
            case ObjectValue object -> {
                Map<String, Object> fields = new LinkedHashMap<>();
                object.getObjectFields().forEach(field -> fields.put(
                        field.getName(), literal(field.getValue(), variables)));
                yield fields;
            }
            default -> null;
        };
    }

    private static Number number(BigInteger value) {
        return value.bitLength() < Long.SIZE ? (Number) value.longValue() : value;
    }
}
