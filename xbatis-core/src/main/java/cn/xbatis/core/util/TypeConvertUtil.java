/*
 *  Copyright (c) 2024-2026, Ai东 (abc-127@live.cn) xbatis.
 *
 *  Licensed under the Apache License, Version 2.0 (the "License").
 *  you may not use this file except in compliance with the License.
 *  You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 *  Unless required by applicable law or agreed to in writing, software distributed under the License is distributed on an "AS IS" BASIS,WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *  See the License for the specific language governing permissions and limitations under the License.
 *
 */

package cn.xbatis.core.util;

import cn.xbatis.core.mybatis.typeHandler.EnumSupport;

import java.lang.reflect.Array;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 默认值转换
 */
public final class TypeConvertUtil {

    private static final DateTimeFormatter DEFAULT_DTF = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter DATE_DTF = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private TypeConvertUtil() {
    }

    private static long getMilli(LocalDateTime localDateTime) {
        return localDateTime.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
    }

    private static LocalDateTime toLocalDateTime(long millis) {
        return LocalDateTime.ofInstant(Instant.ofEpochMilli(millis), ZoneId.systemDefault());
    }

    private static LocalDateTime toLocalDateTime(int seconds) {
        return LocalDateTime.ofInstant(Instant.ofEpochSecond(seconds), ZoneId.systemDefault());
    }

    /**
     * 默认值转换
     *
     * @param value
     * @param type
     * @param <T>
     * @return 转换后的值
     */
    public static <T> T convert(Object value, Type type) {
        if (value == null) {
            return null;
        }
        if (value.getClass() == type) {
            return (T) value;
        }

        Class targetType;
        if (type instanceof Class) {
            targetType = (Class) type;
        } else {
            ParameterizedType parameterizedType = (ParameterizedType) type;
            targetType = (Class) parameterizedType.getRawType();
            if (Collection.class.isAssignableFrom(targetType)) {
                return (T) convertToCollection(value, (Class<?>) parameterizedType.getRawType(), (Class<?>) parameterizedType.getActualTypeArguments()[0]);
            } else if (Map.class.isAssignableFrom(targetType)) {
                return (T) convertToMap(value, (Class<?>) parameterizedType.getRawType(), (Class<?>) parameterizedType.getActualTypeArguments()[0], (Class<?>) parameterizedType.getActualTypeArguments()[1]);
            }
        }

        if (targetType.isAssignableFrom(value.getClass())) {
            return (T) value;
        }

        if (value instanceof String && value.equals("")) {
            return null;
        }

        if (targetType.isEnum()) {
            if (EnumSupport.class.isAssignableFrom(targetType)) {
                for (EnumSupport e : (EnumSupport[]) targetType.getEnumConstants()) {
                    if (e.getCode().toString().equals(value.toString())) {
                        return (T) e;
                    }
                }
            } else {
                for (Enum<?> e : (Enum<?>[]) targetType.getEnumConstants()) {
                    if (e.name().equals(value.toString())) {
                        return (T) e;
                    }
                }
            }
            throw new RuntimeException("Can't find default value:" + value + " from enum: " + targetType);
        }

        Object newValue;
        if (targetType == String.class) {
            newValue = value.toString();
        } else if (targetType == Boolean.class || targetType == boolean.class) {
            String v = value.toString().trim();
            if (v.equals("1")) {
                return (T) Boolean.TRUE;
            } else if (v.equals("0")) {
                return (T) Boolean.FALSE;
            } else if (v.equalsIgnoreCase("true")) {
                return (T) Boolean.TRUE;
            } else if (v.equalsIgnoreCase("false")) {
                return (T) Boolean.FALSE;
            }
            throw new RuntimeException("value : " + value + " can't convert to a boolean");
        } else if (targetType == Byte.class || targetType == byte.class) {
            newValue = Byte.valueOf(value.toString());
        } else if (targetType == Short.class || targetType == short.class) {
            newValue = Short.valueOf(value.toString());
        } else if (targetType == Integer.class || targetType == int.class) {
            newValue = Integer.valueOf(value.toString());
        } else if (targetType == Long.class || targetType == long.class) {
            newValue = Long.valueOf(value.toString());
        } else if (targetType == BigDecimal.class) {
            newValue = new BigDecimal(value.toString());
        } else if (targetType == Character.class || targetType == char.class) {
            String s = value.toString();
            newValue = s.isEmpty() ? '\u0000' : value.toString().charAt(0);
        } else if (targetType == Float.class || targetType == float.class) {
            newValue = Float.valueOf(value.toString());
        } else if (targetType == Double.class || targetType == double.class) {
            newValue = Double.valueOf(value.toString());
        } else if (targetType == BigInteger.class) {
            newValue = new BigInteger(value.toString());
        } else if (LocalDateTime.class.isAssignableFrom(targetType)) {
            if (value instanceof Date) {
                newValue = toLocalDateTime(((Date) value).getTime());
            } else if (value instanceof String) {
                if (((String) value).length() == 10) {
                    newValue = LocalDate.parse(value.toString(), DATE_DTF).atStartOfDay();
                } else {
                    newValue = LocalDateTime.parse(value.toString(), DEFAULT_DTF);
                }
            } else if (value instanceof Long || value.getClass() == long.class) {
                newValue = toLocalDateTime(((Long) value));
            } else if (value instanceof Integer || value.getClass() == int.class) {
                newValue = toLocalDateTime(((Integer) value));
            } else if (value instanceof LocalDate) {
                newValue = ((LocalDate) value).atStartOfDay();
            } else {
                throw new RuntimeException("Inconsistent types value : " + value + " can't convert to a " + targetType);
            }
        } else if (Date.class.isAssignableFrom(targetType)) {
            if (value instanceof LocalDate) {
                newValue = new Date(((LocalDate) value).atStartOfDay().atZone(ZoneId.systemDefault()).toInstant().toEpochMilli());
            } else if (value instanceof LocalDateTime) {
                newValue = new Date(((LocalDateTime) value).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli());
            } else if (value instanceof String) {
                newValue = new Date(getMilli(LocalDateTime.parse(value.toString(), DEFAULT_DTF)));
            } else if (value instanceof Long || value.getClass() == long.class) {
                newValue = new Date((Long) value);
            } else if (value instanceof Integer || value.getClass() == int.class) {
                newValue = new Date(((Integer) value).longValue() * 1000);
            } else {
                throw new RuntimeException("Inconsistent types value : " + value + " can't convert to a " + targetType);
            }
        } else if (LocalDate.class.isAssignableFrom(targetType)) {
            if (value instanceof LocalDateTime) {
                newValue = ((LocalDateTime) value).toLocalDate();
            } else if (value instanceof Date) {
                newValue = toLocalDateTime(((Date) value).getTime()).toLocalDate();
            } else if (value instanceof String) {
                newValue = LocalDate.parse(value.toString(), DATE_DTF);
            } else if (value instanceof Long || value.getClass() == long.class) {
                newValue = toLocalDateTime(((Long) value)).toLocalDate();
            } else if (value instanceof Integer || value.getClass() == int.class) {
                newValue = toLocalDateTime(((Integer) value)).toLocalDate();
            } else {
                throw new RuntimeException("Inconsistent types value : " + value + " can't convert to a " + targetType);
            }
        } else if (targetType.isArray()) {
            return (T) convertToArray(value, targetType);
        } else {
            throw new RuntimeException("Inconsistent types value : " + value + " can't convert to a " + targetType);
        }
        return (T) newValue;
    }

    private static Collection createCollection(Class type, List list) {

        if (List.class.isAssignableFrom(type)) {
            if (list == null) {
                return new ArrayList();
            }
            return new ArrayList(list);
        } else {
            if (list == null) {
                return new HashSet();
            }
            return new HashSet(list);
        }

    }

    public static Collection<?> convertToCollection(Object value, Class<?> targetType, Class<?> subType) {
        if (!(value instanceof String) && !(value instanceof Collection)) {
            throw new IllegalArgumentException("只支持字符串和集合");
        }
        if (value instanceof String) {
            if ("[]".equals(value) || "'[]'".equals(value)) {
                value = new String[0];
            } else {
                String v = (String) value;
                if (v.startsWith("[")) {
                    value = v.substring(1, v.length() - 1).split(",");
                } else if (v.startsWith("'[")) {
                    value = v.substring(2, v.length() - 2).split(",");
                } else {
                    value = v.split(",");
                }
            }

            String[] vs = (String[]) value;
            Collection collection;
            if (LinkedList.class.isAssignableFrom(targetType)) {
                collection = new LinkedList();
            } else if (List.class.isAssignableFrom(targetType)) {
                collection = new ArrayList();
            } else if (TreeSet.class.isAssignableFrom(targetType)) {
                collection = new TreeSet();
            } else if (LinkedHashSet.class.isAssignableFrom(targetType)) {
                collection = new LinkedHashSet();
            } else {
                collection = new HashSet();
            }
            for (String i : vs) {
                collection.add(convert(removeQuotes(i), subType));
            }
            return collection;
        } else {
            Collection old = (Collection) value;
            if (old.isEmpty()) {
                return old;
            }

            if (targetType.isAssignableFrom(old.getClass()) && subType.isAssignableFrom(old.stream().findFirst().get().getClass())) {
                return old;
            }

            return createCollection(targetType, (List) old.stream().map(i -> {
                return convert(i, subType);
            }).collect(Collectors.toList()));
        }
    }

    public static Map<?, ?> convertToMap(Object value, Class<?> targetType, Class<?> keyType, Class<?> valueType) {
        if (!(value instanceof String) && !(value instanceof Map)) {
            throw new IllegalArgumentException("只支持字符串和Map");
        }
        if (value instanceof String) {
            if ("{}".equals(value) || "'{}'".equals(value)) {
                value = new String[0];
            } else {
                String v = (String) value;
                if (v.startsWith("{")) {
                    value = v.substring(1, v.length() - 1).split(",");
                } else if (v.startsWith("'{")) {
                    value = v.substring(2, v.length() - 2).split(",");
                } else {
                    value = v.split(",");
                }
            }

            String[] vs = (String[]) value;
            Map map;
            if (LinkedHashMap.class.isAssignableFrom(targetType)) {
                map = new LinkedHashMap();
            } else if (TreeMap.class.isAssignableFrom(targetType)) {
                map = new TreeMap();
            } else {
                map = new HashMap();
            }

            for (int i = 0; i < vs.length; i++) {
                String s = vs[i];
                String[] ss = s.split(":");
                map.put(convert(removeQuotes(ss[0]), keyType), convert(removeQuotes(ss[1]), valueType));
            }
            return map;
        } else {
            Map<Object, Object> old = (Map) value;
            if (old.isEmpty()) {
                return old;
            }

            if (targetType.isAssignableFrom(old.getClass()) && keyType.isAssignableFrom(old.keySet().stream().findFirst().get().getClass()) && valueType.isAssignableFrom(old.values().stream().findFirst().get().getClass())) {
                return old;
            }
            return old.entrySet().stream()
                    .collect(Collectors.toMap(
                            e -> convert(e, keyType),
                            e -> convert(e, valueType)
                    ));
        }
    }

    private static String removeQuotes(String s) {
        if (s == null) {
            return null;
        }
        if (s.startsWith("'") && s.endsWith("'")) {
            return s.substring(1, s.length() - 1);
        } else if (s.startsWith("\"") && s.endsWith("\"")) {
            return s.substring(1, s.length() - 1);
        }
        return s;
    }

    public static <T> T convertToArray(Object value, Class<T> targetType) {
        if (!(targetType == String.class) && !(targetType.isArray()) && !(Collection.class.isAssignableFrom(targetType))) {
            throw new IllegalArgumentException("只支持字符串和数组");
        }
        if (value instanceof String) {
            if ("[]".equals(value) || "'[]'".equals(value)) {
                value = new String[0];
            } else {
                String v = (String) value;
                if (v.startsWith("[")) {
                    value = v.substring(1, v.length() - 1).split(",");
                } else if (v.startsWith("'[")) {
                    value = v.substring(2, v.length() - 2).split(",");
                } else {
                    value = v.split(",");
                }
            }

            Class<?> componentType = targetType.getComponentType();
            String[] vs = (String[]) value;
            Object array = Array.newInstance(componentType, vs.length);
            for (int i = 0; i < vs.length; i++) {
                Array.set(array, i, convert(removeQuotes(vs[i]), componentType));
            }
            return (T) array;
        } else {
            Collection old = (Collection) value;
            Class<?> componentType = targetType.getComponentType();
            if (old.isEmpty()) {
                return (T) Array.newInstance(componentType, 0);
            }
            Object array = Array.newInstance(componentType, old.size());
            Iterator iterator = old.iterator();
            int i = -1;
            while (iterator.hasNext()) {
                i++;
                Array.set(array, i, convert(iterator.next(), componentType));
            }
            return (T) array;
        }
    }

    public static void main(String[] args) {
        List list = TypeConvertUtil.convert(new ArrayList<>(), List.class);
        System.out.println(list);
    }
}
