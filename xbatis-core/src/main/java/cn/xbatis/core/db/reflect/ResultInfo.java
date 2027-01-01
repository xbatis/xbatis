/*
 *  Copyright (c) 2024-2027, Ai东 (abc-127@live.cn) xbatis.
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

package cn.xbatis.core.db.reflect;

import cn.xbatis.core.exception.NotTableClassException;
import cn.xbatis.core.exception.NotTableFieldException;
import cn.xbatis.core.sql.executor.XbatisTable;
import cn.xbatis.core.sql.executor.XbatisTableField;
import cn.xbatis.core.util.FieldUtil;
import cn.xbatis.core.util.StringPool;
import cn.xbatis.db.WhenType;
import cn.xbatis.db.annotations.*;
import db.sql.api.impl.SQLConfig;
import db.sql.api.impl.cmd.Methods;
import db.sql.api.tookit.MethodCallNode;
import db.sql.api.tookit.MethodsCallParser;
import lombok.Data;
import org.apache.ibatis.type.TypeHandler;

import java.lang.annotation.Annotation;
import java.lang.reflect.Field;
import java.lang.reflect.ParameterizedType;
import java.util.*;
import java.util.stream.Collectors;

@Data
public class ResultInfo {

    public final static MethodsCallParser METHODS_CALL_PARSER = new MethodsCallParser();

    public final static XbatisMethodsCallParser METHODS_METHODS_CALL_PARSER = new XbatisMethodsCallParser(Methods.class, true, name -> {
        if ("if".equals(name)) {
            return "if_";
        }
        return name;
    });
    /**
     * 所有的 FetchInfo 包括内嵌的
     */
    private final Map<Class, List<FetchInfo>> fetchInfoMap;

    /**
     * 所有的 FetchInfo 包括内嵌的
     */
    private final Map<Class, Map<String, List<FetchInfo>>> fetchGroupInfoMap;
    /**
     * 所有的 PutValue注解的信息 包括内嵌的
     */
    private final Map<Class, List<PutValueInfo>> putValueInfoMap;
    /**
     * 所有的 PutEnumValue注解的信息 包括内嵌的
     */
    private final Map<Class, List<PutEnumValueInfo>> putEnumValueInfoMap;
    /**
     * 所有的 ResultFieldInfo 不包括内嵌的
     */
    private final List<ResultFieldInfo> resultFieldInfos;

    private final List<String> resultIdFields;
    /**
     * 内嵌信息
     */
    private final List<NestedResultInfo> nestedResultInfos;
    /**
     * 表对应的前缀 包括内嵌的
     */
    private final Map<Class, Map<Integer, String>> tablePrefixes;
    /**
     * 类上的PutValues注解
     */
    private final Map<Class, List<CreatedEventInfo>> createdEventInfos;

    public ResultInfo(Class<?> clazz) {
        ParseResult parseResult = parse(clazz);
        this.fetchInfoMap = Collections.unmodifiableMap(parseResult.fetchInfoMap);
        this.putValueInfoMap = Collections.unmodifiableMap(parseResult.putValueInfoMap);
        this.putEnumValueInfoMap = Collections.unmodifiableMap(parseResult.putEnumValueInfoMap);
        this.resultFieldInfos = Collections.unmodifiableList(parseResult.resultFieldInfos);
        this.resultIdFields = Collections.unmodifiableList(parseResult.resultIdFields);
        this.tablePrefixes = Collections.unmodifiableMap(parseResult.tablePrefixes);
        this.nestedResultInfos = Collections.unmodifiableList(parseResult.nestedResultInfos);
        this.createdEventInfos = Collections.unmodifiableMap(parseResult.createdEventInfos.stream().collect(Collectors.groupingBy(CreatedEventInfo::getClazz)));
        this.checkMergeFetchInfo(this.fetchInfoMap);
        Map<Class, Map<String, List<FetchInfo>>> fetchGroupInfoMap = new HashMap<>();
        for (Map.Entry<Class, List<FetchInfo>> entry : fetchInfoMap.entrySet()) {
            fetchGroupInfoMap.put(entry.getKey(), entry.getValue().stream().collect(Collectors.groupingBy(FetchInfo::getFetchGroup)));
        }
        this.fetchGroupInfoMap = Collections.unmodifiableMap(fetchGroupInfoMap);
    }

    private static ParseResult parse(Class<?> clazz) {
        ResultEntity resultEntity = clazz.getAnnotation(ResultEntity.class);
        Objects.requireNonNull(resultEntity);
        ParseResult parseResult = new ParseResult();
        parseResultEntity(clazz, "", parseResult, clazz, resultEntity, false);
        if (parseResult.resultIdFields.isEmpty()) {
            parseResult.resultFieldInfos.forEach(i -> {
                if (i instanceof ResultTableFieldInfo) {
                    ResultTableFieldInfo resultTableFieldInfo = (ResultTableFieldInfo) i;
                    if (resultTableFieldInfo.getTableFieldInfo() != null && resultTableFieldInfo.getTableFieldInfo().isTableId()) {
                        resultTableFieldInfo.setResultId(true);
                    }
                }
            });
        }
        resetNestedResultId(parseResult.nestedResultInfos);
        return parseResult;
    }

    private static final void resetNestedResultId(List<NestedResultInfo> nestedResultInfos) {
        nestedResultInfos.forEach(i -> {
            if (i.getResultIdFields().isEmpty()) {
                i.getResultFieldInfos().forEach(j -> {
                    if (j instanceof ResultTableFieldInfo) {
                        ResultTableFieldInfo resultTableFieldInfo = (ResultTableFieldInfo) j;
                        if (resultTableFieldInfo.getTableFieldInfo() != null && resultTableFieldInfo.getTableFieldInfo().isTableId()) {
                            resultTableFieldInfo.setResultId(true);
                        }
                    }
                });
            }
            resetNestedResultId(i.getNestedResultInfos());
        });
    }

    private static void parseResultEntity(Class root, String path, ParseResult parseResult, Class<?> clazz, ResultEntity resultEntity, boolean deepField) {
        if (clazz.isAnnotationPresent(CreatedEvent.class)) {
            parseResult.createdEventInfos.add(new CreatedEventInfo(clazz, clazz.getAnnotation(CreatedEvent.class)));
        }
        TableInfo resultEntityTableInfo = resultEntity.value().isAnnotationPresent(Table.class) ? Tables.get(resultEntity.value()) : null;

        int tableCount = 0;
        if (Objects.nonNull(resultEntityTableInfo)) {
            tableCount = createPrefix(resultEntity.value(), resultEntity.storey(), parseResult.tablePrefixes, tableCount);
        } else if (resultEntity.value() != Void.class) {
            throw new NotTableClassException(root, path, resultEntity.value());
        }

        List<Field> fieldList = FieldUtil.getFields(clazz);

        for (Field field : fieldList) {
            field.setAccessible(true);
            String fieldPath = path == null || path.isEmpty() ? field.getName() : path + "." + field.getName();

            FieldInfo fieldInfo = new FieldInfo(root, field);
            Map<Class<? extends Annotation>, Annotation> annotationMap = AnnotationUtil.getAnnotations(root, field, fieldInfo.getTypeClass()
                    , ResultField.class, ResultCalcField.class, Fetch.class, NestedResultEntity.class
                    , PutValue.class, PutEnumValue.class, ResultEntityField.class, ResultId.class
            );

            boolean resultId = annotationMap.containsKey(ResultId.class);

            if (resultId) {
                parseResult.resultIdFields.add(field.getName());
            }

            if (annotationMap.containsKey(ResultField.class)) {
                //普通字段
                ResultField resultField = (ResultField) annotationMap.get(ResultField.class);
                parseResult.resultFieldInfos.add(new ResultFieldInfo(clazz, field, resultField, resultId));
                continue;
            }

            if (annotationMap.containsKey(ResultCalcField.class)) {
                //计算字段
                ResultCalcField resultCalcField = (ResultCalcField) annotationMap.get(ResultCalcField.class);
                tableCount = parseResultCalcField(root, fieldPath, parseResult, resultEntity.storey(), resultEntityTableInfo, parseResult.resultFieldInfos, clazz, field, resultCalcField, tableCount, resultId);
                continue;
            }

            if (annotationMap.containsKey(Fetch.class)) {
                if (resultId) {
                    throw buildException(clazz, fieldInfo.getField(), "@Fetch", "", " field can't marker @ResultId");
                }
                //Fetch
                Fetch fetch = (Fetch) annotationMap.get(Fetch.class);
                tableCount = parseFetch(root, fieldPath, parseResult, resultEntity.storey(), resultEntityTableInfo, parseResult.resultFieldInfos, clazz, field, fetch, tableCount);
                continue;
            }

            if (annotationMap.containsKey(NestedResultEntity.class)) {
                if (resultId) {
                    throw buildException(clazz, fieldInfo.getField(), "@NestedResultEntity", "", " field can't marker @ResultId");
                }

                //内嵌类字段
                NestedResultEntity nestedResultEntity = (NestedResultEntity) annotationMap.get(NestedResultEntity.class);

                Class<?> nestedTargetEntityType = nestedResultEntity.target();
                if (nestedTargetEntityType == Void.class) {
                    Class<?> filedFinalClass = new FieldInfo(clazz, field).getFinalClass();
                    if (filedFinalClass.isAnnotationPresent(Table.class)) {
                        nestedTargetEntityType = filedFinalClass;
                    } else if (filedFinalClass.isAnnotationPresent(ResultEntity.class)) {
                        ResultEntity resultEntity2 = filedFinalClass.getAnnotation(ResultEntity.class);
                        nestedTargetEntityType = resultEntity2.value();
                    }
                }

                NestedResultInfo nestedResultInfo = new NestedResultInfo(clazz, field, nestedResultEntity, nestedTargetEntityType, new ArrayList<>(), new ArrayList<>());
                parseResult.nestedResultInfos.add(nestedResultInfo);

                tableCount = parseNestedResultEntity(clazz, fieldPath, parseResult, nestedResultInfo, nestedTargetEntityType, field, nestedResultEntity, tableCount);
                continue;
            }

            if (annotationMap.containsKey(PutValue.class)) {
                //PutValue
                PutValue putValue = (PutValue) annotationMap.get(PutValue.class);
                tableCount = parsePutValue(root, fieldPath, parseResult, resultEntity.storey(), resultEntityTableInfo, parseResult.resultFieldInfos, clazz, field, putValue, tableCount);
                continue;
            }

            if (field.isAnnotationPresent(PutEnumValue.class)) {
                //PutEnumValue
                PutEnumValue putEnumValue = (PutEnumValue) annotationMap.get(PutEnumValue.class);
                tableCount = parsePutEnumValue(root, fieldPath, parseResult, resultEntity.storey(), resultEntityTableInfo, parseResult.resultFieldInfos, clazz, field, putEnumValue, tableCount);
                continue;
            }


            if (Objects.isNull(resultEntityTableInfo)) {
                throw new NotTableClassException(root, path, clazz);
            }

            ResultEntityField resultEntityField = (ResultEntityField) annotationMap.get(ResultEntityField.class);
            tableCount = parseResultEntityField(root, fieldPath, parseResult, resultEntity.storey(), resultEntityTableInfo, parseResult.resultFieldInfos, clazz, field, resultEntityField, tableCount, deepField, resultId);
        }
    }

    private static int parseResultEntityField(Class root, String path, ParseResult parseResult, int parentStorey, TableInfo currentTableInfo, List<ResultFieldInfo> resultFieldInfos, Class<?> clazz, Field field, ResultEntityField resultEntityField, int tableCount, boolean deepField, boolean resultId) {
        TableInfo tableInfo;
        TableFieldInfo tableFieldInfo;
        String tableFieldName;
        Class<?> entity;


        if (resultEntityField != null) {
            if (resultEntityField.target() != Void.class) {
                entity = resultEntityField.target();
                tableInfo = Tables.get(entity);
                if (Objects.isNull(tableInfo)) {
                    throw new NotTableClassException(root, path, entity);
                }
            } else {
                entity = currentTableInfo.getType();
                tableInfo = currentTableInfo;
            }
            tableFieldName = resultEntityField.property();
            if (tableFieldName.isEmpty()) {
                tableFieldName = field.getName();
            }
        } else {
            tableInfo = currentTableInfo;
            entity = currentTableInfo.getType();
            tableFieldName = field.getName();
        }

        tableFieldInfo = tableInfo.getFieldInfo(tableFieldName);
        if (Objects.isNull(tableFieldInfo)) {
            throw new NotTableFieldException(clazz, path, entity, tableFieldName);
        }

        int storey;
        if (resultEntityField != null && resultEntityField.storey() != -1) {
            storey = resultEntityField.storey();
        } else if (currentTableInfo == tableInfo) {
            storey = parentStorey;
        } else {
            storey = 1;
        }

        if (currentTableInfo.getType() != entity || parentStorey != storey) {
            tableCount = createPrefix(entity, storey, parseResult.tablePrefixes, tableCount);
        }

        //获取前缀
        String tablePrefix = getTablePrefix(parseResult.tablePrefixes, entity, storey);
        //表字段
        resultFieldInfos.add(new ResultTableFieldInfo(clazz, storey, tablePrefix, tableInfo, tableFieldInfo, field, !deepField, resultId));

        return tableCount;
    }

    /**
     * 解析内嵌字段
     *
     * @param parseResult        解析结果
     * @param nestedResultInfo   内嵌信息
     * @param sourceField        字段
     * @param nestedResultEntity 内嵌注解
     * @param tableCount         当前表个数
     * @return 当前已存在表的个数
     */
    private static int parseNestedResultEntity(Class root, String path, ParseResult parseResult, NestedResultInfo nestedResultInfo, Class<?> nestedTargetEntityType, Field sourceField, NestedResultEntity nestedResultEntity, int tableCount) {
        //添加前缀
        tableCount = createPrefix(nestedTargetEntityType, nestedResultEntity.storey(), parseResult.tablePrefixes, tableCount);

        Class targetType = nestedResultInfo.getFieldInfo().getFinalClass();

        //是否隐射的实体类
        boolean fieldTypeIsEntity = targetType.isAnnotationPresent(Table.class);
        if (!fieldTypeIsEntity) {
            if (targetType.isAnnotationPresent(CreatedEvent.class)) {
                parseResult.createdEventInfos.add(new CreatedEventInfo(targetType, (CreatedEvent) targetType.getAnnotation(CreatedEvent.class)));
            }
        }

        TableInfo tableInfo = Tables.get(nestedTargetEntityType);
        if (Objects.isNull(tableInfo)) {
            throw new NotTableClassException(root, path, nestedTargetEntityType);
        }

        for (Field field : FieldUtil.getFields(targetType)) {
            field.setAccessible(true);
            String fieldPath = path == null || path.isEmpty() ? field.getName() : path + "." + field.getName();
            FieldInfo fieldInfo = new FieldInfo(root, field);
            Map<Class<? extends Annotation>, Annotation> annotationMap = AnnotationUtil.getAnnotations(root, field, fieldInfo.getTypeClass()
                    , ResultField.class, ResultCalcField.class, Fetch.class, NestedResultEntity.class, ResultEntityField.class
                    , PutValue.class, PutEnumValue.class, NestedResultEntityField.class, ResultId.class
            );

            boolean resultId = annotationMap.containsKey(ResultId.class);

            if (resultId) {
                nestedResultInfo.getResultIdFields().add(field.getName());
            }

            if (annotationMap.containsKey(ResultField.class)) {
                //普通字段
                ResultField resultField = (ResultField) annotationMap.get(ResultField.class);
                nestedResultInfo.getResultFieldInfos().add(new ResultFieldInfo(targetType, field, resultField, resultId));
                continue;
            }

            if (annotationMap.containsKey(ResultCalcField.class)) {
                //计算字段
                ResultCalcField resultCalcField = (ResultCalcField) annotationMap.get(ResultCalcField.class);
                tableCount = parseResultCalcField(root, fieldPath, parseResult, nestedResultEntity.storey(), tableInfo, nestedResultInfo.getResultFieldInfos(), targetType, field, resultCalcField, tableCount, resultId);
                continue;
            }

            if (annotationMap.containsKey(Fetch.class)) {
                if (resultId) {
                    throw buildException(targetType, fieldInfo.getField(), "@Fetch", "", " field can't marker @ResultId");
                }
                //Fetch
                Fetch fetch = (Fetch) annotationMap.get(Fetch.class);
                FieldInfo fetchFieldInfo = new FieldInfo(targetType, sourceField);
                Class parseType = fetchFieldInfo.getFinalClass();

                tableCount = parseFetch(root, fieldPath, parseResult, nestedResultEntity.storey(), tableInfo, nestedResultInfo.getResultFieldInfos(), parseType, field, fetch, tableCount);
                continue;
            }

            if (annotationMap.containsKey(NestedResultEntity.class)) {
                if (resultId) {
                    throw buildException(targetType, fieldInfo.getField(), "@NestedResultEntity", "", " field can't marker @ResultId");
                }

                //内嵌类字段
                NestedResultEntity newNestedResultEntity = (NestedResultEntity) annotationMap.get(NestedResultEntity.class);
                Class<?> newNestedTargetEntityType = newNestedResultEntity.target();
                if (newNestedTargetEntityType == Void.class) {
                    Class<?> filedFinalClass = new FieldInfo(targetType, field).getFinalClass();
                    if (filedFinalClass.isAnnotationPresent(Table.class)) {
                        newNestedTargetEntityType = filedFinalClass;
                    } else if (filedFinalClass.isAnnotationPresent(ResultEntity.class)) {
                        ResultEntity resultEntity2 = filedFinalClass.getAnnotation(ResultEntity.class);
                        newNestedTargetEntityType = resultEntity2.value();
                    }
                }
                NestedResultInfo newNestedResultInfo = new NestedResultInfo(targetType, field, newNestedResultEntity, newNestedTargetEntityType, new ArrayList<>(), new ArrayList<>());
                nestedResultInfo.getNestedResultInfos().add(newNestedResultInfo);
                tableCount = parseNestedResultEntity(root, fieldPath, parseResult, newNestedResultInfo, newNestedTargetEntityType, field, newNestedResultEntity, tableCount);
                continue;
            }

            if (field.isAnnotationPresent(ResultEntityField.class)) {
                ResultEntityField resultEntityField = (ResultEntityField) annotationMap.get(ResultEntityField.class);
                tableCount = parseResultEntityField(root, fieldPath, parseResult, nestedResultEntity.storey(), tableInfo, nestedResultInfo.getResultFieldInfos(), targetType, field, resultEntityField, tableCount, true, resultId);
                continue;
            }

            if (field.isAnnotationPresent(PutValue.class)) {
                //PutValue
                PutValue putValue = (PutValue) annotationMap.get(PutValue.class);
                tableCount = parsePutValue(root, fieldPath, parseResult, nestedResultEntity.storey(), tableInfo, nestedResultInfo.getResultFieldInfos(), targetType, field, putValue, tableCount);
                continue;
            }

            if (field.isAnnotationPresent(PutEnumValue.class)) {
                //PutEnumValue
                PutEnumValue putEnumValue = (PutEnumValue) annotationMap.get(PutEnumValue.class);
                tableCount = parsePutEnumValue(root, fieldPath, parseResult, nestedResultEntity.storey(), tableInfo, nestedResultInfo.getResultFieldInfos(), targetType, field, putEnumValue, tableCount);
                continue;
            }
            NestedResultEntityField nestedResultEntityField = (NestedResultEntityField) annotationMap.get(NestedResultEntityField.class);
            tableCount = parseNestedResultEntityField(root, fieldPath, parseResult, nestedResultEntity.storey(), tableInfo, nestedResultInfo, targetType, field, fieldTypeIsEntity, nestedResultEntityField, tableCount, resultId);
        }

        return tableCount;
    }

    private static int parseNestedResultEntityField(Class root, String path, ParseResult parseResult, int parentStorey, TableInfo currentTableInfo, NestedResultInfo nestedResultInfo, Class<?> clazz, Field field, boolean fieldTypeIsEntity, NestedResultEntityField nestedResultEntityField, int tableCount, boolean resultId) {
        String targetFieldName = field.getName();
        if (Objects.nonNull(nestedResultEntityField)) {
            targetFieldName = nestedResultEntityField.value();
        }

        TableFieldInfo tableFieldInfo = currentTableInfo.getFieldInfo(targetFieldName);
        if (Objects.nonNull(tableFieldInfo) && fieldTypeIsEntity) {
            if (!tableFieldInfo.getTableFieldAnnotation().exists()) {
                return tableCount;
            }
            if (!tableFieldInfo.getTableFieldAnnotation().select()) {
                return tableCount;
            }
        }
        if (Objects.isNull(tableFieldInfo)) {
            throw new NotTableFieldException(root, path, currentTableInfo.getType(), field.getName());
        }

        //获取前缀
        String tablePrefix = getTablePrefix(parseResult.tablePrefixes, currentTableInfo.getType(), parentStorey);

        //表字段
        nestedResultInfo.getResultFieldInfos().add(new ResultTableFieldInfo(clazz, parentStorey, tablePrefix, currentTableInfo, tableFieldInfo, field, false, resultId));
        return tableCount;
    }

    private static RuntimeException buildException(Class clazz, Field field, String annotationName, String annotationPropertyName, String message) {
        return new RuntimeException(clazz.getName() + "." + field.getName() + " " + annotationName + "  config error,the " + annotationPropertyName + ":" + message);
    }

    private static Object[] getFetchFinalColumn(ParseResult parseResult, List<ResultFieldInfo> resultFieldInfos, int tableCount, Class clazz, Field field, String path, TableInfo fetchTableInfo, int storey, String property) {
        TableFieldInfo fetchFieldInfo;
        fetchFieldInfo = fetchTableInfo.getFieldInfo(property);

        if (Objects.isNull(fetchFieldInfo)) {
            throw new NotTableFieldException(clazz, path, fetchTableInfo.getType(), property);
        }

        //以字段为基础的查询
        //创建前缀
        tableCount = createPrefix(fetchTableInfo.getType(), storey, parseResult.tablePrefixes, tableCount);
        //获取前缀
        String tablePrefix = getTablePrefix(parseResult.tablePrefixes, fetchTableInfo.getType(), storey);

        resultFieldInfos.add(new ResultTableFieldInfo(false, clazz, storey, tablePrefix, fetchTableInfo, fetchFieldInfo, field, false, false));
        return new Object[]{tableCount, tablePrefix + fetchFieldInfo.getColumnName(), fetchFieldInfo};
    }

    /**
     * 解析内嵌字段
     *
     * @param parseResult      解析结果
     * @param currentTableInfo 当前对应TableInfo
     * @param field            字段
     * @param tableCount       当前表个数
     * @param parentStorey     父层的storey，如果Fetch的storey为-1，则使用parentStorey的值
     * @return 当前已存在表的个数
     */
    private static int parseFetch(Class root, String path, ParseResult parseResult, int parentStorey, TableInfo currentTableInfo, List<ResultFieldInfo> resultFieldInfos, Class<?> clazz, Field field, Fetch fetch, int tableCount) {
        String valueColumn = fetch.column();

        TableInfo fetchTableInfo;
        if (fetch.source() != Void.class) {
            if (!fetch.source().isAnnotationPresent(Table.class)) {
                throw new NotTableClassException(root, path, fetch.source());
            }
            fetchTableInfo = Tables.get(fetch.source());
        } else {
            //如果没有设置Fetch source 字段，则当前作用域的TableInfo
            fetchTableInfo = currentTableInfo;
        }

        int storey;
        if (fetch.storey() != -1) {
            storey = fetch.storey();
        } else if (currentTableInfo == fetchTableInfo) {
            storey = parentStorey;
        } else {
            storey = 1;
        }

        if (StringPool.EMPTY.equals(valueColumn)) {
            Object[] objs = getFetchFinalColumn(parseResult, resultFieldInfos, tableCount, clazz, field, path + ".property", fetchTableInfo, storey, fetch.property());
            tableCount = (int) objs[0];
            valueColumn = (String) objs[1];
        }

        FieldInfo fieldInfo = new FieldInfo(clazz, field);

        Class returnType = fieldInfo.getFinalClass();

        if (fieldInfo.getTypeClass() == Ref.class) {
            if (Collection.class.isAssignableFrom(fieldInfo.getFinalClass())) {
                ParameterizedType type = (ParameterizedType) ((ParameterizedType) fieldInfo.getFieldType()).getActualTypeArguments()[0];
                returnType = (Class) type.getActualTypeArguments()[0];
                fieldInfo = new FieldInfo(clazz, field, fieldInfo.getFieldType(), fieldInfo.getTypeClass(), returnType, true);
            }
        }

        if (!returnType.isAnnotationPresent(Table.class)) {
            if (returnType.isAnnotationPresent(CreatedEvent.class)) {
                parseResult.createdEventInfos.add(new CreatedEventInfo(returnType, (CreatedEvent) returnType.getAnnotation(CreatedEvent.class)));
            }
        }

        List<FetchWhenInfo> fetchWhenInfos = new ArrayList<>();

        if (fetch.when().length % 3 != 0) {
            if (fetch.when().length != 1 || !fetch.when()[0].isEmpty()) {
                throw buildException(clazz, fieldInfo.getField(), "@Fetch", "when", " must be even number");
            }
        } else {
            for (int i = 0; i < fetch.when().length; i += 3) {
                String name = fetch.when()[i];
                Object[] objs = getFetchFinalColumn(parseResult, resultFieldInfos, tableCount, clazz, field, path + ".when", fetchTableInfo, storey, name);
                tableCount = (int) objs[0];
                String logic = WhenType.WHEN_TYPE_MAP.get(fetch.when()[i + 1]);
                if (Objects.isNull(logic)) {
                    throw new RuntimeException(clazz.getName() + "." + fieldInfo.getField().getName() + " @Fetch when logic error, the logic:" + fetch.when()[i + 1] + " is not support");
                }
                fetchWhenInfos.add(new FetchWhenInfo((TableFieldInfo) objs[2], (String) objs[1], logic, fetch.when()[i + 2]));
            }
        }

        parseResult.fetchInfoMap.computeIfAbsent(clazz, key -> new ArrayList<>()).add(new FetchInfo(clazz, fieldInfo, fetch, returnType, valueColumn, fetchWhenInfos));
        return tableCount;
    }

    /**
     * 解析计算字段
     *
     * @param parseResult      解析结果
     * @param currentTableInfo 当前对应TableInfo
     * @param field            字段
     * @param tableCount       当前表个数
     * @param parentStorey     父层的storey，如果Fetch的storey为-1，则使用parentStorey的值
     * @param resultCalcField  注解
     * @return 当前已存在表的个数
     */
    private static int parseResultCalcField(Class root, String path, ParseResult parseResult, int parentStorey, TableInfo currentTableInfo, List<ResultFieldInfo> resultFieldInfos, Class<?> clazz, Field field, ResultCalcField resultCalcField, int tableCount, boolean resultId) {
        String value = resultCalcField.value();

        TableInfo tableInfo;
        if (resultCalcField.target() != Void.class) {
            if (!resultCalcField.target().isAnnotationPresent(Table.class)) {
                throw new NotTableClassException(root, path, resultCalcField.target());
            }
            tableInfo = Tables.get(resultCalcField.target());
        } else {
            //如果没有设置Fetch source 字段，则当前作用域的TableInfo
            tableInfo = currentTableInfo;
        }

        int storey;
        if (resultCalcField.storey() != -1) {
            storey = resultCalcField.storey();
        } else if (currentTableInfo == tableInfo) {
            storey = parentStorey;
        } else {
            storey = 1;
        }

        //以字段为基础的查询
        //创建前缀
        tableCount = createPrefix(tableInfo.getType(), storey, parseResult.tablePrefixes, tableCount);


        List<TableFieldInfo> tableFieldInfoList = new ArrayList<>();


        int startIndex = 0;

        int pos = -1;
        String annotationName = ResultCalcField.class.getSimpleName();
        String annotationPropertyName = "value";

        Object sql;
        if (value.startsWith("[") && value.endsWith("]")) {
            final XbatisTable table = new XbatisTable(tableInfo);
            MethodCallNode methodCallNode = METHODS_CALL_PARSER.parse(value.substring(1, value.length() - 1));
            if (methodCallNode == null) {
                throw buildException(clazz, field, ResultCalcField.class.getSimpleName(), annotationPropertyName, "format error");
            }

            METHODS_METHODS_CALL_PARSER.parser(methodCallNode, arg -> {
                if (arg instanceof String) {
                    String str = (String) arg;
                    if (str.startsWith("'")) {
                        return str.substring(1, str.length() - 1);
                    } else {
                        if (str.startsWith("{") && str.endsWith("}")) {
                            //适配旧的
                            str = str.substring(1, str.length() - 1);
                        }
                        TableFieldInfo tableFieldInfo = tableInfo.getFieldInfo(str);
                        if (Objects.isNull(tableFieldInfo)) {
                            throw buildException(clazz, field, annotationName, annotationPropertyName, str + " is not a entity field");
                        }
                        return new XbatisTableField(table, tableFieldInfo);
                    }
                }
                return arg;
            });
            sql = methodCallNode;
        } else {
            StringBuilder sqlBuilder = new StringBuilder();
            while (true) {
                int start = value.indexOf("{", startIndex);
                if (start == -1) {
                    if (sqlBuilder.length() == 0 && value.length() <= 2) {
                        throw buildException(clazz, field, ResultCalcField.class.getSimpleName(), annotationPropertyName, "format error");
                    } else {
                        sqlBuilder.append(value, startIndex, value.length());
                        break;
                    }
                }
                int end = value.indexOf("}", start);
                if (end == -1) {
                    throw buildException(clazz, field, annotationName, annotationPropertyName, "format error");
                }
                String property = value.substring(start + 1, end);

                String[] arr = property.split("\\.");
                if (arr.length > 2) {
                    throw buildException(clazz, field, annotationName, annotationPropertyName, "format error");
                }

                property = arr[arr.length - 1];
                TableFieldInfo tableFieldInfo = tableInfo.getFieldInfo(property);
                if (Objects.isNull(tableFieldInfo)) {
                    throw buildException(clazz, field, annotationName, annotationPropertyName, property + " is not a entity field");
                }
                sqlBuilder.append(value, startIndex, start);
                sqlBuilder.append("{").append(++pos).append("}");
                tableFieldInfoList.add(tableFieldInfo);
                startIndex = end + 1;
            }
            sql = sqlBuilder.toString();
        }

        TableFieldInfo[] tableFieldInfos = tableFieldInfoList.toArray(new TableFieldInfo[0]);
        resultFieldInfos.add(new ResultCalcFieldInfo(clazz, storey, tableInfo, tableFieldInfos, field, resultCalcField, sql, resultId));

        return tableCount;
    }

    /**
     * 解析内嵌字段
     *
     * @param parseResult      解析结果
     * @param currentTableInfo 当前对应TableInfo
     * @param field            字段
     * @param tableCount       当前表个数
     * @param parentStorey     父层的storey，如果Fetch的storey为-1，则使用parentStorey的值
     * @return 当前已存在表的个数
     */
    private static int parsePutValue(Class root, String path, ParseResult parseResult, int parentStorey, TableInfo currentTableInfo, List<ResultFieldInfo> resultFieldInfos, Class clazz, Field field, PutValue putValue, int tableCount) {
        TableInfo putTableInfo;
        if (putValue.source() == Void.class) {
            putTableInfo = currentTableInfo;
        } else {
            if (!putValue.source().isAnnotationPresent(Table.class)) {
                throw new NotTableClassException(root, path, putValue.source());
            }
            putTableInfo = Tables.get(putValue.source());
        }

        int storey;
        if (putValue.storey() != -1) {
            storey = putValue.storey();
        } else if (currentTableInfo == putTableInfo) {
            storey = parentStorey;
        } else {
            storey = 1;
        }

        String[] properties = putValue.property().split(",");
        String[] valuesColumn = new String[properties.length];
        Class<?>[] valueTypes = new Class[properties.length];
        TypeHandler<?>[] valuesTypeHandler = new TypeHandler[properties.length];
        for (int i = 0; i < properties.length; i++) {
            String property = properties[i].trim();
            TableFieldInfo fetchFieldInfo = putTableInfo.getFieldInfo(property);

            if (Objects.isNull(fetchFieldInfo)) {
                throw new NotTableFieldException(clazz, path, putTableInfo.getType(), property);
            }
            //创建前缀
            tableCount = createPrefix(putTableInfo.getType(), storey, parseResult.tablePrefixes, tableCount);
            //获取前缀
            String tablePrefix = getTablePrefix(parseResult.tablePrefixes, putTableInfo.getType(), storey);

            resultFieldInfos.add(new ResultTableFieldInfo(false, clazz, storey, tablePrefix, putTableInfo, fetchFieldInfo, field, false, false));

            valuesColumn[i] = tablePrefix + fetchFieldInfo.getColumnName();
            valuesTypeHandler[i] = fetchFieldInfo.getTypeHandler();
            valueTypes[i] = fetchFieldInfo.getFieldInfo().getTypeClass();
        }

        parseResult.putValueInfoMap.computeIfAbsent(clazz, key -> new ArrayList<>()).add(new PutValueInfo(clazz, field, putValue, valueTypes, valuesColumn, valuesTypeHandler));
        return tableCount;
    }

    /**
     * 解析内嵌字段
     *
     * @param parseResult      解析结果
     * @param currentTableInfo 当前对应TableInfo
     * @param field            字段
     * @param tableCount       当前表个数
     * @param parentStorey     父层的storey，如果Fetch的storey为-1，则使用parentStorey的值
     * @return 当前已存在表的个数
     */
    private static int parsePutEnumValue(Class root, String path, ParseResult parseResult, int parentStorey, TableInfo currentTableInfo, List<ResultFieldInfo> resultFieldInfos, Class clazz, Field field, PutEnumValue putEnumValue, int tableCount) {
        TableInfo putEnumTableInfo;
        if (putEnumValue.source() == Void.class) {
            putEnumTableInfo = currentTableInfo;
        } else {
            if (!putEnumValue.source().isAnnotationPresent(Table.class)) {
                throw new NotTableClassException(root, path, putEnumValue.source());
            }
            putEnumTableInfo = Tables.get(putEnumValue.source());
        }

        TableFieldInfo putEnumFieldInfo = putEnumTableInfo.getFieldInfo(putEnumValue.property());

        if (Objects.isNull(putEnumFieldInfo)) {
            throw new NotTableFieldException(clazz, path, putEnumTableInfo.getType(), putEnumValue.property());
        }
        int storey;
        if (putEnumValue.storey() != -1) {
            storey = putEnumValue.storey();
        } else if (currentTableInfo == putEnumTableInfo) {
            storey = parentStorey;
        } else {
            storey = 1;
        }

        //创建前缀
        tableCount = createPrefix(putEnumTableInfo.getType(), storey, parseResult.tablePrefixes, tableCount);
        //获取前缀
        String tablePrefix = getTablePrefix(parseResult.tablePrefixes, putEnumTableInfo.getType(), storey);

        resultFieldInfos.add(new ResultTableFieldInfo(false, clazz, storey, tablePrefix, putEnumTableInfo, putEnumFieldInfo, field, false, false));

        String valueColumn = tablePrefix + putEnumFieldInfo.getColumnName();
        TypeHandler<?> valueTypeHandler = putEnumFieldInfo.getTypeHandler();
        parseResult.putEnumValueInfoMap.computeIfAbsent(clazz, key -> new ArrayList<>()).add(new PutEnumValueInfo(new FieldInfo(clazz, field), putEnumValue, putEnumFieldInfo.getFieldInfo().getTypeClass(), valueColumn, valueTypeHandler));
        return tableCount;
    }

    /**
     * 返回 新的index
     *
     * @param entity          实体类
     * @param storey          存储层级
     * @param entityPrefixMap 实体类前缀 map
     * @param tableCount      当前表个数
     * @return
     */
    private static int createPrefix(Class entity, int storey, Map<Class, Map<Integer, String>> entityPrefixMap, int tableCount) {
        if (Objects.nonNull(entity) && entity != Void.class) {
            tableCount++;
            String prefix;
            if (tableCount == 1) {
                prefix = "";
            } else {
                prefix = "x" + tableCount + SQLConfig.getTableColumnAutoAsSplit();
            }
            if (!addPrefix(entityPrefixMap, entity, storey, prefix)) {
                tableCount--;
            }
        }

        return tableCount;
    }

    private static boolean addPrefix(Map<Class, Map<Integer, String>> entityPrefixMap, Class<?> entityType, int storey, String prefix) {
        Map<Integer, String> prefixMap = entityPrefixMap.computeIfAbsent(entityType, key -> new HashMap<>());
        if (prefixMap.containsKey(storey)) {
            return false;
        }
        prefixMap.put(storey, prefix);
        return true;
    }

    /**
     * 获取表的前缀
     *
     * @param entityPrefixMap
     * @param entity          实体类的类型
     * @param storey          实体类存储层级
     * @return 前缀
     */
    private static String getTablePrefix(Map<Class, Map<Integer, String>> entityPrefixMap, Class<?> entity, int storey) {
        String prefix = entityPrefixMap.get(entity).get(storey);
        Objects.requireNonNull(prefix);
        return prefix;
    }

    private static void checkSameFetchConfig(FetchInfo o1, FetchInfo o2) {
        if (!Objects.equals(o1.getFetch().column(), o2.getFetch().column())) {
            throw new RuntimeException("the mergeGroup field of " + o1.getFieldInfo().getClazz() + "." + o1.getFieldInfo().getField() + " @Fetch(column) not same, please check");
        }
        if (!Objects.equals(o1.getFetch().propertyType(), o2.getFetch().propertyType())) {
            throw new RuntimeException("the mergeGroup field of " + o1.getFieldInfo().getClazz() + "." + o1.getFieldInfo().getField() + " @Fetch(propertyType) not same, please check");
        }
        if (!Objects.equals(o1.getFetch().source(), o2.getFetch().source())) {
            throw new RuntimeException("the mergeGroup field of " + o1.getFieldInfo().getClazz() + "." + o1.getFieldInfo().getField() + " @Fetch(source) not same, please check");
        }
        if (!Objects.equals(o1.getFetch().storey(), o2.getFetch().storey())) {
            throw new RuntimeException("the mergeGroup field of " + o1.getFieldInfo().getClazz() + "." + o1.getFieldInfo().getField() + " @Fetch(storey) not same, please check");
        }
        if (!Objects.equals(o1.getFetch().middle(), o2.getFetch().middle())) {
            throw new RuntimeException("the mergeGroup field of " + o1.getFieldInfo().getClazz() + "." + o1.getFieldInfo().getField() + " @Fetch(middle) not same, please check");
        }
        if (!Objects.equals(o1.getFetch().middleSourceProperty(), o2.getFetch().middleSourceProperty())) {
            throw new RuntimeException("the mergeGroup field of " + o1.getFieldInfo().getClazz() + "." + o1.getFieldInfo().getField() + " @Fetch(middleSourceProperty) not same, please check");
        }
        if (!Objects.equals(o1.getFetch().middleTargetProperty(), o2.getFetch().middleTargetProperty())) {
            throw new RuntimeException("the mergeGroup field of " + o1.getFieldInfo().getClazz() + "." + o1.getFieldInfo().getField() + " @Fetch(middleTargetProperty) not same, please check");
        }
        if (!Objects.equals(o1.getFetch().target(), o2.getFetch().target())) {
            throw new RuntimeException("the mergeGroup field of " + o1.getFieldInfo().getClazz() + "." + o1.getFieldInfo().getField() + " @Fetch(target) not same, please check");
        }
        if (!Objects.equals(o1.getFetch().targetProperty(), o2.getFetch().targetProperty())) {
            throw new RuntimeException("the mergeGroup field of " + o1.getFieldInfo().getClazz() + "." + o1.getFieldInfo().getField() + " @Fetch(targetProperty) not same, please check");
        }
        if (!Objects.equals(o1.getFetch().orderBy(), o2.getFetch().orderBy())) {
            throw new RuntimeException("the mergeGroup field of " + o1.getFieldInfo().getClazz() + "." + o1.getFieldInfo().getField() + " @Fetch(orderBy) not same, please check");
        }
        if (!Objects.equals(o1.getFetch().multiValueErrorIgnore(), o2.getFetch().multiValueErrorIgnore())) {
            throw new RuntimeException("the mergeGroup field of " + o1.getFieldInfo().getClazz() + "." + o1.getFieldInfo().getField() + " @Fetch(multiValueErrorIgnore) not same, please check");
        }
        if (!Objects.equals(o1.getFetch().memoryLimit(), o2.getFetch().memoryLimit())) {
            throw new RuntimeException("the mergeGroup field of " + o1.getFieldInfo().getClazz() + "." + o1.getFieldInfo().getField() + " @Fetch(memoryLimit) not same, please check");
        }
        if (!Objects.equals(o1.getFetch().otherConditions(), o2.getFetch().otherConditions())) {
            throw new RuntimeException("the mergeGroup field of " + o1.getFieldInfo().getClazz() + "." + o1.getFieldInfo().getField() + " @Fetch(otherConditions) not same, please check");
        }
        if (!Objects.equals(o1.getFetch().logicDeleteStrategy(), o2.getFetch().logicDeleteStrategy())) {
            throw new RuntimeException("the mergeGroup field of " + o1.getFieldInfo().getClazz() + "." + o1.getFieldInfo().getField() + " @Fetch(logicDeleteStrategy) not same, please check");
        }
        if (o1.getFetch().targetSelectProperty().isEmpty() || o2.getFetch().targetSelectProperty().isEmpty()) {
            if (o1.getFieldInfo().getFinalClass() != o2.getFieldInfo().getFinalClass()) {
                throw new RuntimeException("the mergeGroup field of " + o1.getFieldInfo().getClazz() + "." + o1.getFieldInfo().getField() + " when targetSelectProperty not set, the field type must be same, please check");
            }
        }
        if (!Objects.equals(o1.getFetch().needFilter(), o2.getFetch().needFilter())) {
            throw new RuntimeException("the mergeGroup field of " + o1.getFieldInfo().getClazz() + "." + o1.getFieldInfo().getField() + " @Fetch(needFilter) not same, please check");
        }
    }

    private void checkMergeFetchInfo(Map<Class, List<FetchInfo>> fetchInfoMap) {
        if (fetchInfoMap == null || fetchInfoMap.isEmpty()) {
            return;
        }
        for (List<FetchInfo> fetchInfos : fetchInfoMap.values()) {
            // 1. 显式按 mergeGroup 分组
            Map<String, List<FetchInfo>> groupMap = fetchInfos.stream()
                    .filter(i -> !i.getFetch().mergeGroup().isEmpty())
                    .collect(Collectors.groupingBy(i -> i.getFetch().mergeGroup()));

            // 2. 对每组内的元素逐一和基准项比较
            for (List<FetchInfo> group : groupMap.values()) {
                if (group.size() < 2) {
                    continue;
                }
                FetchInfo base = group.get(0);
                for (int i = 1; i < group.size(); i++) {
                    checkSameFetchConfig(base, group.get(i));
                }
            }
        }
    }

    public List<ResultFieldInfo> getResultFieldInfos() {
        return resultFieldInfos;
    }

    public List<NestedResultInfo> getNestedResultInfos() {
        return nestedResultInfos;
    }

    public Map<Class, List<FetchInfo>> getFetchInfoMap() {
        return fetchInfoMap;
    }

    public Map<Class, Map<String, List<FetchInfo>>> getFetchGroupInfoMap() {
        return fetchGroupInfoMap;
    }

    public Map<Class, Map<Integer, String>> getTablePrefixes() {
        return tablePrefixes;
    }

    public ResultFieldInfo getFieldInfo(Field field) {
        for (ResultFieldInfo resultFieldInfo : resultFieldInfos) {
            if (resultFieldInfo.getField().equals(field)) {
                return resultFieldInfo;
            }
        }
        return null;
    }

    public ResultFieldInfo getFieldInfo(Class<?> clazz, String fieldName) {
        for (ResultFieldInfo resultFieldInfo : resultFieldInfos) {
            if (resultFieldInfo.getFieldInfo().getClazz().equals(clazz) && resultFieldInfo.getField().getName().equals(fieldName)) {
                return resultFieldInfo;
            }
        }
        return null;
    }

    static class ParseResult {

        public final Map<Class, List<FetchInfo>> fetchInfoMap = new HashMap<>();

        public final List<ResultFieldInfo> resultFieldInfos = new ArrayList<>();

        public final List<String> resultIdFields = new ArrayList<>();

        public final List<NestedResultInfo> nestedResultInfos = new ArrayList<>();

        public final Map<Class, Map<Integer, String>> tablePrefixes = new HashMap<>();

        public final Map<Class, List<PutValueInfo>> putValueInfoMap = new HashMap<>();

        public final Map<Class, List<PutEnumValueInfo>> putEnumValueInfoMap = new HashMap<>();

        public final List<CreatedEventInfo> createdEventInfos = new ArrayList<>();
    }
}
