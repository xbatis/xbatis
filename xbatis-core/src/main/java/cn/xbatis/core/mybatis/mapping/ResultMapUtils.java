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

package cn.xbatis.core.mybatis.mapping;

import cn.xbatis.core.db.reflect.*;
import cn.xbatis.core.mybatis.configuration.MybatisConfiguration;
import cn.xbatis.core.mybatis.executor.XbatisIdUtil;
import cn.xbatis.core.util.FieldUtil;
import cn.xbatis.db.UnknownTypeHandler;
import cn.xbatis.db.annotations.ResultEntity;
import cn.xbatis.db.annotations.ResultField;
import cn.xbatis.db.annotations.ResultId;
import cn.xbatis.db.annotations.Table;
import db.sql.api.impl.tookit.SqlUtil;
import db.sql.api.tookit.PropertyNamer;
import org.apache.ibatis.mapping.ResultFlag;
import org.apache.ibatis.mapping.ResultMap;
import org.apache.ibatis.mapping.ResultMapping;
import org.apache.ibatis.type.JdbcType;
import org.apache.ibatis.type.TypeHandler;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.*;

public final class ResultMapUtils {


    private ResultMapUtils() {

    }

    public static ResultMap addAndGetResultMap(MybatisConfiguration configuration, Class clazz) {
        String id = XbatisIdUtil.convertResultMapIdPath(clazz.getName());
        if (configuration.hasResultMap(id)) {
            return configuration.getResultMap(id);
        }

        synchronized (clazz) {
            if (configuration.hasResultMap(id)) {
                return configuration.getResultMap(id);
            }

            List<ResultMapping> resultMappings = null;
            if (clazz.isAnnotationPresent(Table.class)) {
                resultMappings = getEntityResultMappings(configuration, clazz);
            } else if (clazz.isAnnotationPresent(ResultEntity.class)) {
                resultMappings = getResultEntityResultMappings(configuration, clazz);
            }
            ResultMap resultMap = null;
            if (Objects.nonNull(resultMappings)) {
                resultMap = new ResultMap.Builder(configuration, id, clazz, resultMappings, false).build();
                configuration.addResultMap(resultMap);
            } else if (Map.class.isAssignableFrom(clazz)) {
                resultMap = new ResultMap.Builder(configuration, id, clazz, Collections.emptyList(), true).build();
                configuration.addResultMap(resultMap);
            } else if (clazz.isEnum()) {
                //枚举不管
                return null;
            } else if (Objects.nonNull(clazz.getPackage()) && !clazz.getPackage().getName().startsWith("java")) {
                resultMap = new ResultMap.Builder(configuration, id, clazz, getNormalResultMappings(configuration, clazz), true).build();
                configuration.addResultMap(resultMap);
            }
            return resultMap;
        }
    }

    private static List<ResultMapping> createResultMapping(MybatisConfiguration configuration, boolean isResultId, FieldInfo fieldInfo, String columnName, JdbcType jdbcType, Class<? extends TypeHandler<?>> typeHandler, boolean fieldNameMapping) {
        List<ResultMapping> list = new ArrayList<>();
        Set<String> mappedColumn = new HashSet<>();
        if (mappedColumn.add(columnName)) {
            list.add(configuration.buildResultMapping(isResultId, fieldInfo, columnName, jdbcType, typeHandler));
        }

        if (!Modifier.isFinal(fieldInfo.getField().getModifiers())) {
            //非 final字段的话 大小写 和 特殊 SysUser$$id 都配置上
            list.add(configuration.buildResultMapping(isResultId, fieldInfo, SqlUtil.getAsName(fieldInfo.getClazz(), fieldInfo.getField()), jdbcType, typeHandler));
            if (fieldNameMapping && mappedColumn.add(fieldInfo.getField().getName())) {
                list.add(configuration.buildResultMapping(isResultId, fieldInfo, fieldInfo.getField().getName(), jdbcType, typeHandler));
            }
        }
        return list;
    }

    private static List<ResultMapping> getEntityResultMappings(MybatisConfiguration configuration, Class entity) {
        TableInfo tableInfo = Tables.get(entity);
        List<ResultMapping> resultMappings = new ArrayList<>(tableInfo.getTableFieldInfos().size() * 2);
        for (TableFieldInfo tableFieldInfo : tableInfo.getTableFieldInfos()) {
            resultMappings.addAll(createResultMapping(configuration, tableFieldInfo.isTableId(), tableFieldInfo.getFieldInfo(), tableFieldInfo.getColumnName(), tableFieldInfo.getTableFieldAnnotation().jdbcType(), tableFieldInfo.getTableFieldAnnotation().typeHandler(), true));
        }
        return Collections.unmodifiableList(resultMappings);
    }

    /**
     * 普通对象
     *
     * @param configuration
     * @param clazz
     * @return
     */
    private static List<ResultMapping> getNormalResultMappings(MybatisConfiguration configuration, Class clazz) {
        List<Field> list = FieldUtil.getFields(clazz);

        List<ResultMapping> resultMappings = new ArrayList<>(list.size() * 4);
        list.forEach(field -> {
            Class<? extends TypeHandler<?>> typeHandler = UnknownTypeHandler.class;
            FieldInfo fieldInfo = new FieldInfo(clazz, field);
            if (field.isAnnotationPresent(cn.xbatis.db.annotations.TypeHandler.class)) {
                cn.xbatis.db.annotations.TypeHandler th = field.getAnnotation(cn.xbatis.db.annotations.TypeHandler.class);
                typeHandler = th.value();
            }

            boolean resultId = field.isAnnotationPresent(ResultId.class);

            JdbcType jdbcType = JdbcType.UNDEFINED;
            Set<String> mappedColumns = new HashSet<>();

            if (!Modifier.isFinal(fieldInfo.getField().getModifiers())) {
                //非 final字段的话 大小写 和 特殊 SysUser$$id 都配置上
                if (field.isAnnotationPresent(ResultField.class)) {
                    ResultField resultField = field.getAnnotation(ResultField.class);
                    jdbcType = resultField.jdbcType();
                    typeHandler = resultField.typeHandler();
                    for (String columnName : resultField.value()) {
                        if (!columnName.isEmpty() && mappedColumns.add(columnName)) {
                            resultMappings.add(configuration.buildResultMapping(resultId, fieldInfo, columnName, jdbcType, typeHandler));
                        }
                    }
                }

                resultMappings.add(configuration.buildResultMapping(resultId, fieldInfo, SqlUtil.getAsName(clazz, field), jdbcType, typeHandler));
                if (mappedColumns.add(field.getName())) {
                    resultMappings.add(configuration.buildResultMapping(resultId, fieldInfo, field.getName(), jdbcType, typeHandler));
                }
            }

            String underscore = PropertyNamer.camelToUnderscore(field.getName());
            if (mappedColumns.add(underscore)) {
                resultMappings.add(configuration.buildResultMapping(resultId, fieldInfo, underscore, jdbcType, typeHandler));
            }
        });

        return Collections.unmodifiableList(resultMappings);
    }

    private static List<ResultMapping> getResultEntityResultMappings(MybatisConfiguration configuration, Class clazz) {
        ResultInfo resultInfo = ResultInfos.get(clazz);

        List<ResultMapping> resultMappings = new ArrayList<>();

        //普通字段（多个） 构建
        resultMappings.addAll(createResultMapping(configuration, resultInfo.getResultFieldInfos()));

        //内嵌字段（多个） 构建
        resultMappings.addAll(createNestedResultMapping(configuration, resultInfo.getNestedResultInfos(), XbatisIdUtil.convertResultMapIdPath(clazz.getName())));
        return Collections.unmodifiableList(resultMappings);
    }

    /**
     * 多个内嵌构建
     *
     * @param configuration
     * @param nestedResultInfos
     * @return
     */
    private static List<ResultMapping> createNestedResultMapping(MybatisConfiguration configuration, List<NestedResultInfo> nestedResultInfos, String path) {
        List<ResultMapping> resultMappings = new ArrayList<>();
        nestedResultInfos.forEach(item -> resultMappings.add(createNestedResultMapping(configuration, item, path)));
        return resultMappings;
    }

    /**
     * 单个内嵌构建
     *
     * @param configuration
     * @param nestedResultInfo
     * @return
     */
    private static ResultMapping createNestedResultMapping(MybatisConfiguration configuration, NestedResultInfo nestedResultInfo, String parentPath) {

        // 内嵌ID
        String nestedPath = parentPath + "-" + nestedResultInfo.getField().getName();

        List<ResultMapping> nestedMappings = new ArrayList<>();

        //处理普通字段
        nestedMappings.addAll(createResultMapping(configuration, nestedResultInfo.getResultFieldInfos()));

        nestedMappings.addAll(createNestedResultMapping(configuration, nestedResultInfo.getNestedResultInfos(), nestedPath));

        Class targetType = nestedResultInfo.getFieldInfo().getFinalClass();

        //注册内嵌 ResultMap
        ResultMap resultMap = new ResultMap.Builder(configuration, nestedPath, targetType, nestedMappings, false).build();

        configuration.addResultMap(resultMap);

        List<ResultFlag> resultFlags = new ArrayList<>();
        if (Modifier.isFinal(nestedResultInfo.getField().getModifiers())) {
            resultFlags.add(ResultFlag.CONSTRUCTOR);
        }

        //构建内嵌ResultMapping
        return new ResultMapping.Builder(configuration, nestedResultInfo.getField().getName())
                .javaType(nestedResultInfo.getFieldInfo().getTypeClass())
                .jdbcType(JdbcType.UNDEFINED)
                .flags(resultFlags)
                .nestedResultMapId(nestedPath).build();
    }


    /**
     * 多个ResultFieldInfo 构建ResultMapping
     *
     * @param configuration
     * @param resultFieldInfos
     * @return
     */
    private static List<ResultMapping> createResultMapping(MybatisConfiguration configuration, List<ResultFieldInfo> resultFieldInfos) {
        List<ResultMapping> resultMappings = new ArrayList<>();
        //  字段 构建
        resultFieldInfos.stream().forEach(item -> {
            if (item.isResultMapping()) {
                if (item instanceof ResultTableFieldInfo) {
                    ResultTableFieldInfo resultTableFieldInfo = (ResultTableFieldInfo) item;
                    resultMappings.addAll(createResultMapping(configuration, resultTableFieldInfo));
                } else {
                    resultMappings.addAll(createResultMapping(configuration, item));
                }
            } else {
                // 非映射字段 注入空列映射
                resultMappings.add(configuration.buildResultMapping(false, item.getFieldInfo(), "", JdbcType.UNDEFINED, UnknownTypeHandler.class));
            }

        });
        return resultMappings;
    }

    /**
     * 根据 ResultFieldInfo 构建ResultMapping
     *
     * @param configuration
     * @param resultFieldInfo
     */
    private static List<ResultMapping> createResultMapping(MybatisConfiguration configuration, ResultFieldInfo resultFieldInfo) {
        List<ResultMapping> resultMappingList = new ArrayList<>(5);
        Set<String> mappedColumn = new HashSet<>();
        ResultMapping resultMapping;
        if (!resultFieldInfo.isFieldNameMapping()) {
            // 非映射字段 注入空列映射
            resultMappingList.add(configuration.buildResultMapping(false, resultFieldInfo.getFieldInfo(), "", JdbcType.UNDEFINED, UnknownTypeHandler.class));
        } else if (mappedColumn.add(resultFieldInfo.getMappingColumnName())) {
            resultMapping = configuration.buildResultMapping(resultFieldInfo.isResultId(), resultFieldInfo.getFieldInfo(), resultFieldInfo.getMappingColumnName(), resultFieldInfo.getJdbcType(), resultFieldInfo.getTypeHandler());
            resultMappingList.add(resultMapping);
        }
        if (Modifier.isFinal(resultFieldInfo.getFieldInfo().getField().getModifiers())) {
            //final字段的话 就映射一个
            return resultMappingList;
        }

        String sqlAsName = SqlUtil.getAsName(resultFieldInfo.getFieldInfo().getClazz(), resultFieldInfo.getFieldInfo().getField());
        if (mappedColumn.add(sqlAsName)) {
            resultMapping = configuration.buildResultMapping(resultFieldInfo.isResultId(), resultFieldInfo.getFieldInfo(), sqlAsName, resultFieldInfo.getJdbcType(), resultFieldInfo.getTypeHandler());
            resultMappingList.add(resultMapping);
        }

        if (resultFieldInfo.getOtherMappingColumnNames() != null) {
            for (String otherMappingColumnName : resultFieldInfo.getOtherMappingColumnNames()) {
                if (otherMappingColumnName.isEmpty() || !mappedColumn.add(otherMappingColumnName)) {
                    continue;
                }
                resultMapping = configuration.buildResultMapping(resultFieldInfo.isResultId(), resultFieldInfo.getFieldInfo(), otherMappingColumnName, resultFieldInfo.getJdbcType(), resultFieldInfo.getTypeHandler());
                resultMappingList.add(resultMapping);
                mappedColumn.add(otherMappingColumnName);
            }
        }

        if (resultFieldInfo.isFieldNameMapping() && mappedColumn.add(resultFieldInfo.getField().getName())) {
            resultMapping = configuration.buildResultMapping(resultFieldInfo.isResultId(), resultFieldInfo.getFieldInfo(), resultFieldInfo.getField().getName(), resultFieldInfo.getJdbcType(), resultFieldInfo.getTypeHandler());
            resultMappingList.add(resultMapping);
        }

        return resultMappingList;
    }

    /**
     * 根据 ResultTableFieldInfo 构建ResultMapping
     *
     * @param configuration
     * @param resultTableFieldInfo
     * @return
     */
    private static List<ResultMapping> createResultMapping(MybatisConfiguration configuration, ResultTableFieldInfo resultTableFieldInfo) {
        return createResultMapping(configuration, resultTableFieldInfo.isResultId(), resultTableFieldInfo.getFieldInfo(), resultTableFieldInfo.getMappingColumnName(), resultTableFieldInfo.getJdbcType(), resultTableFieldInfo.getTypeHandler(), resultTableFieldInfo.isFieldNameMapping());
    }
}
