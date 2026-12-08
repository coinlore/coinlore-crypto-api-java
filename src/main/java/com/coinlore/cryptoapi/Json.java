package com.coinlore.cryptoapi;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * A JSON value from the API: an object, array, string, number, boolean or null.
 *
 * <p>Reading never throws for a missing key or index: {@link #get(String)} returns a
 * missing value whose accessors return {@code null}, so lookups can be chained:
 *
 * <pre>{@code
 * BigDecimal usd = response.data().get("bitcoin").get("prices").getDecimal("USD");
 * }</pre>
 *
 * <p>Numbers keep their exact text, so {@link #asDecimal()} loses no precision.
 */
public final class Json implements Iterable<Json> {
    /** The kind of a JSON value. */
    public enum Type { OBJECT, ARRAY, STRING, NUMBER, BOOLEAN, NULL, MISSING }

    static final Json NULL = new Json(Type.NULL, null);
    static final Json MISSING = new Json(Type.MISSING, null);
    static final Json TRUE = new Json(Type.BOOLEAN, Boolean.TRUE);
    static final Json FALSE = new Json(Type.BOOLEAN, Boolean.FALSE);

    private final Type type;
    // Map<String, Json>, List<Json>, String (also the text of a number) or Boolean.
    private final Object value;

    private Json(Type type, Object value) {
        this.type = type;
        this.value = value;
    }

    static Json object(Map<String, Json> members) {
        return new Json(Type.OBJECT, Collections.unmodifiableMap(members));
    }

    static Json array(List<Json> items) {
        return new Json(Type.ARRAY, Collections.unmodifiableList(items));
    }

    static Json string(String text) {
        return new Json(Type.STRING, text);
    }

    static Json number(String text) {
        return new Json(Type.NUMBER, text);
    }

    /** Parses JSON text. */
    public static Json parse(String text) {
        return new JsonParser(text).parseDocument();
    }

    /** The kind of this value. */
    public Type type() {
        return type;
    }

    /** Whether this is a JSON object. */
    public boolean isObject() {
        return type == Type.OBJECT;
    }

    /** Whether this is a JSON array. */
    public boolean isArray() {
        return type == Type.ARRAY;
    }

    /** Whether this is JSON null or a missing key or index. */
    public boolean isNull() {
        return type == Type.NULL || type == Type.MISSING;
    }

    /** Whether this is a missing key or index. */
    public boolean isMissing() {
        return type == Type.MISSING;
    }

    /** A member of an object, or a missing value. */
    public Json get(String key) {
        if (type != Type.OBJECT) {
            return MISSING;
        }
        Json member = members().get(key);
        return member == null ? MISSING : member;
    }

    /** An item of an array, or a missing value. */
    public Json get(int index) {
        if (type != Type.ARRAY || index < 0 || index >= items().size()) {
            return MISSING;
        }
        return items().get(index);
    }

    /** Whether an object has this key. */
    public boolean has(String key) {
        return type == Type.OBJECT && members().containsKey(key);
    }

    /** The number of members of an object or items of an array, otherwise 0. */
    public int size() {
        if (type == Type.OBJECT) {
            return members().size();
        }
        return type == Type.ARRAY ? items().size() : 0;
    }

    /** The keys of an object, in order, or an empty set. */
    public Set<String> keys() {
        return type == Type.OBJECT ? members().keySet() : Collections.emptySet();
    }

    /** The items of an array, or an empty list. */
    public List<Json> items() {
        if (type != Type.ARRAY) {
            return Collections.emptyList();
        }
        @SuppressWarnings("unchecked")
        List<Json> list = (List<Json>) value;
        return list;
    }

    /** The members of an object, in order, or an empty map. */
    public Map<String, Json> members() {
        if (type != Type.OBJECT) {
            return Collections.emptyMap();
        }
        @SuppressWarnings("unchecked")
        Map<String, Json> map = (Map<String, Json>) value;
        return map;
    }

    /** Iterates the items of an array. */
    @Override
    public Iterator<Json> iterator() {
        return items().iterator();
    }

    /** A string, or a number's text; {@code null} for anything else. */
    public String asString() {
        return type == Type.STRING || type == Type.NUMBER ? (String) value : null;
    }

    /** A decimal string or number as an exact {@link BigDecimal}, or {@code null}. */
    public BigDecimal asDecimal() {
        String text = asString();
        if (text == null || text.isEmpty()) {
            return null;
        }
        try {
            return new BigDecimal(text.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** A number as a double, or {@code null}. About 15 significant digits. */
    public Double asDouble() {
        BigDecimal decimal = asDecimal();
        return decimal == null ? null : decimal.doubleValue();
    }

    /** A whole number as a long, or {@code null}. */
    public Long asLong() {
        BigDecimal decimal = asDecimal();
        if (decimal == null) {
            return null;
        }
        try {
            return decimal.longValueExact();
        } catch (ArithmeticException e) {
            return null;
        }
    }

    /** A whole number as an int, or {@code null}. */
    public Integer asInt() {
        Long number = asLong();
        return number == null || number != number.intValue() ? null : number.intValue();
    }

    /** A boolean, or {@code null}. */
    public Boolean asBoolean() {
        return type == Type.BOOLEAN ? (Boolean) value : null;
    }

    /** Shorthand for {@code get(key).asString()}. */
    public String getString(String key) {
        return get(key).asString();
    }

    /** Shorthand for {@code get(key).asDecimal()}. */
    public BigDecimal getDecimal(String key) {
        return get(key).asDecimal();
    }

    /** Shorthand for {@code get(key).asDouble()}. */
    public Double getDouble(String key) {
        return get(key).asDouble();
    }

    /** Shorthand for {@code get(key).asLong()}. */
    public Long getLong(String key) {
        return get(key).asLong();
    }

    /** Shorthand for {@code get(key).asInt()}. */
    public Integer getInt(String key) {
        return get(key).asInt();
    }

    /** Shorthand for {@code get(key).asBoolean()}. */
    public Boolean getBoolean(String key) {
        return get(key).asBoolean();
    }

    /** This value as JSON text. A missing value is written as null. */
    @Override
    public String toString() {
        StringBuilder out = new StringBuilder();
        write(out);
        return out.toString();
    }

    private void write(StringBuilder out) {
        switch (type) {
            case OBJECT:
                out.append('{');
                boolean first = true;
                for (Map.Entry<String, Json> member : members().entrySet()) {
                    if (!first) {
                        out.append(',');
                    }
                    first = false;
                    quote(out, member.getKey());
                    out.append(':');
                    member.getValue().write(out);
                }
                out.append('}');
                break;
            case ARRAY:
                out.append('[');
                for (int i = 0; i < items().size(); i++) {
                    if (i > 0) {
                        out.append(',');
                    }
                    items().get(i).write(out);
                }
                out.append(']');
                break;
            case STRING:
                quote(out, (String) value);
                break;
            case NUMBER:
                out.append((String) value);
                break;
            case BOOLEAN:
                out.append(value);
                break;
            default:
                out.append("null");
        }
    }

    private static void quote(StringBuilder out, String text) {
        out.append('"');
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            switch (c) {
                case '"': out.append("\\\""); break;
                case '\\': out.append("\\\\"); break;
                case '\n': out.append("\\n"); break;
                case '\r': out.append("\\r"); break;
                case '\t': out.append("\\t"); break;
                default:
                    if (c < 0x20) {
                        out.append(String.format("\\u%04x", (int) c));
                    } else {
                        out.append(c);
                    }
            }
        }
        out.append('"');
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Json && toString().equals(other.toString());
    }

    @Override
    public int hashCode() {
        return toString().hashCode();
    }

    /** A small strict JSON parser. Numbers keep their text. */
    private static final class JsonParser {
        private final String text;
        private int pos;
        private int depth;

        JsonParser(String text) {
            this.text = text;
        }

        Json parseDocument() {
            Json value = parseValue();
            skipWhitespace();
            if (pos != text.length()) {
                throw error("unexpected text after the JSON value");
            }
            return value;
        }

        private Json parseValue() {
            skipWhitespace();
            if (pos >= text.length()) {
                throw error("unexpected end of JSON");
            }
            char c = text.charAt(pos);
            switch (c) {
                case '{': return parseObject();
                case '[': return parseArray();
                case '"': return string(parseString());
                case 't': return literal("true", TRUE);
                case 'f': return literal("false", FALSE);
                case 'n': return literal("null", NULL);
                default:
                    if (c == '-' || (c >= '0' && c <= '9')) {
                        return parseNumber();
                    }
                    throw error("unexpected character '" + c + "'");
            }
        }

        private Json parseObject() {
            enter();
            pos++;
            Map<String, Json> members = new LinkedHashMap<>();
            skipWhitespace();
            if (peek('}')) {
                pos++;
                depth--;
                return object(members);
            }
            while (true) {
                skipWhitespace();
                if (!peek('"')) {
                    throw error("expected a string key");
                }
                String key = parseString();
                skipWhitespace();
                expect(':');
                members.put(key, parseValue());
                skipWhitespace();
                if (peek(',')) {
                    pos++;
                } else {
                    expect('}');
                    depth--;
                    return object(members);
                }
            }
        }

        private Json parseArray() {
            enter();
            pos++;
            List<Json> items = new ArrayList<>();
            skipWhitespace();
            if (peek(']')) {
                pos++;
                depth--;
                return array(items);
            }
            while (true) {
                items.add(parseValue());
                skipWhitespace();
                if (peek(',')) {
                    pos++;
                } else {
                    expect(']');
                    depth--;
                    return array(items);
                }
            }
        }

        private String parseString() {
            pos++; // opening quote
            StringBuilder out = new StringBuilder();
            while (pos < text.length()) {
                char c = text.charAt(pos++);
                if (c == '"') {
                    return out.toString();
                }
                if (c == '\\') {
                    if (pos >= text.length()) {
                        break;
                    }
                    char escape = text.charAt(pos++);
                    switch (escape) {
                        case '"': out.append('"'); break;
                        case '\\': out.append('\\'); break;
                        case '/': out.append('/'); break;
                        case 'b': out.append('\b'); break;
                        case 'f': out.append('\f'); break;
                        case 'n': out.append('\n'); break;
                        case 'r': out.append('\r'); break;
                        case 't': out.append('\t'); break;
                        case 'u':
                            if (pos + 4 > text.length()) {
                                throw error("bad unicode escape");
                            }
                            try {
                                out.append((char) Integer.parseInt(text.substring(pos, pos + 4), 16));
                            } catch (NumberFormatException e) {
                                throw error("bad unicode escape");
                            }
                            pos += 4;
                            break;
                        default:
                            throw error("bad escape '\\" + escape + "'");
                    }
                } else if (c < 0x20) {
                    throw error("control character in string");
                } else {
                    out.append(c);
                }
            }
            throw error("unterminated string");
        }

        private Json parseNumber() {
            int start = pos;
            if (peek('-')) {
                pos++;
            }
            digits();
            if (peek('.')) {
                pos++;
                digits();
            }
            if (peek('e') || peek('E')) {
                pos++;
                if (peek('+') || peek('-')) {
                    pos++;
                }
                digits();
            }
            return number(text.substring(start, pos));
        }

        private void digits() {
            int start = pos;
            while (pos < text.length() && Character.isDigit(text.charAt(pos)) && text.charAt(pos) < 128) {
                pos++;
            }
            if (pos == start) {
                throw error("expected a digit");
            }
        }

        private Json literal(String word, Json value) {
            if (!text.startsWith(word, pos)) {
                throw error("unexpected text");
            }
            pos += word.length();
            return value;
        }

        private void enter() {
            if (++depth > 512) {
                throw error("JSON nested too deeply");
            }
        }

        private boolean peek(char c) {
            return pos < text.length() && text.charAt(pos) == c;
        }

        private void expect(char c) {
            if (!peek(c)) {
                throw error("expected '" + c + "'");
            }
            pos++;
        }

        private void skipWhitespace() {
            while (pos < text.length()) {
                char c = text.charAt(pos);
                if (c != ' ' && c != '\n' && c != '\r' && c != '\t') {
                    return;
                }
                pos++;
            }
        }

        private IllegalArgumentException error(String message) {
            return new IllegalArgumentException("Invalid JSON at position " + pos + ": " + message);
        }
    }
}
