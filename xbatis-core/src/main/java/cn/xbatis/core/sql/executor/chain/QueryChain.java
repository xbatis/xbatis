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

package cn.xbatis.core.sql.executor.chain;

import cn.xbatis.core.db.reflect.*;
import cn.xbatis.core.mybatis.mapper.BaseMapper;
import cn.xbatis.core.mybatis.mapper.MybatisMapper;
import cn.xbatis.core.sql.executor.BaseQuery;
import cn.xbatis.core.sql.util.SelectClassUtil;
import cn.xbatis.db.annotations.NestedResultEntity;
import cn.xbatis.db.annotations.ResultEntity;
import cn.xbatis.db.annotations.Table;
import cn.xbatis.page.IPager;
import db.sql.api.Cmd;
import db.sql.api.GetterFun;
import db.sql.api.impl.cmd.struct.Where;
import db.sql.api.tookit.LambdaUtil;
import org.apache.ibatis.cursor.Cursor;

import java.lang.reflect.Field;
import java.util.*;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * 查询链路
 */
public class QueryChain<T> extends BaseQuery<QueryChain<T>, T> {

    protected BaseMapper mapper;

    protected boolean autoSelect = true;

    protected Class<?> entityType;

    protected QueryChain() {

    }

    public QueryChain(MybatisMapper<T> mapper) {
        this.mapper = mapper;
    }

    public QueryChain(MybatisMapper<T> mapper, Where where) {
        super(where);
        this.mapper = mapper;
    }

    public QueryChain(BaseMapper mapper, Class<T> entityType) {
        this.mapper = mapper;
        this.entityType = entityType;
    }

    public QueryChain(BaseMapper mapper, Class<T> entityType, Where where) {
        super(where);
        this.mapper = mapper;
        this.entityType = entityType;
    }

    /**
     * 非特殊情况 请使用of静态方法
     * 使用此方法后 后续执行查询需调用一次withMapper(Mapper)方法
     *
     * @param <T>
     * @return 自己
     */
    public static <T> QueryChain<T> create() {
        return new QueryChain<>();
    }

    public static <T> QueryChain<T> of(MybatisMapper<T> mapper) {
        return new QueryChain<>(mapper);
    }

    public static <T> QueryChain<T> of(MybatisMapper<T> mapper, Where where) {
        return new QueryChain<>(mapper, where);
    }

    public static <T> QueryChain<T> of(BaseMapper mapper, Class<T> entityType) {
        return new QueryChain<>(mapper, entityType);
    }

    public static <T> QueryChain<T> of(BaseMapper mapper, Class<T> entityType, Where where) {
        return new QueryChain<>(mapper, entityType, where);
    }

    public Class<?> getEntityType() {
        if (entityType != null) {
            return entityType;
        }
        if (mapper instanceof MybatisMapper) {
            this.entityType = ((MybatisMapper) mapper).getEntityType();
        } else {
            throw new RuntimeException("you need specify entityType");
        }

        return entityType;
    }

    public QueryChain<T> disableAutoSelect() {
        this.autoSelect = false;
        return this;
    }

    public <T2> QueryChain<T2> returnType(Class<T2> returnType) {
        return (QueryChain<T2>) super.setReturnType(returnType);
    }

    public <T2> QueryChain<T2> returnType(Class<T2> returnType, Consumer<T2> consumer) {
        return (QueryChain<T2>) super.setReturnType(returnType, consumer);
    }

    public <V> QueryChain<Map<String, V>> returnMap() {
        return (QueryChain) super.setReturnType(Map.class);
    }

    public <V> QueryChain<Map<String, V>> returnMap(Consumer<Map<String, V>> consumer) {
        return (QueryChain) super.setReturnType(Map.class, (Consumer) consumer);
    }

    public <V> QueryChain<Map<String, V>> returnMap(Boolean callSetOnNulls) {
        this.callSetOnNulls = callSetOnNulls;
        return (QueryChain) super.setReturnType(Map.class);
    }

    public <V> QueryChain<Map<String, V>> returnMap(Boolean callSetOnNulls, Consumer<Map<String, V>> consumer) {
        this.callSetOnNulls = callSetOnNulls;
        return (QueryChain) super.setReturnType(Map.class, (Consumer) consumer);
    }

    public <V> QueryChain<Map<String, V>> returnMap(Boolean callSetOnNulls, Boolean mapUnderscoreToCamelCase) {
        this.callSetOnNulls = callSetOnNulls;
        this.mapUnderscoreToCamelCase = mapUnderscoreToCamelCase;
        return (QueryChain) super.setReturnType(Map.class);
    }

    public <V> QueryChain<Map<String, V>> returnMap(Boolean callSetOnNulls, Boolean mapUnderscoreToCamelCase, Consumer<Map<String, V>> consumer) {
        this.callSetOnNulls = callSetOnNulls;
        this.mapUnderscoreToCamelCase = mapUnderscoreToCamelCase;
        return (QueryChain) super.setReturnType(Map.class, (Consumer) consumer);
    }

    public QueryChain<T> setDefault() {
        return this.setDefault(false);
    }

    public QueryChain<T> setDefault(boolean forCount) {
        if (autoSelect && (Objects.isNull(this.select) || this.select.getSelectField().isEmpty())) {
            if (forCount) {
                this.selectCountAll();
            } else {
                boolean hasSetSelect = false;
                if (Objects.nonNull(this.returnType)) {
                    hasSetSelect = !SelectClassUtil.select(this, this.returnType).isEmpty();
                }
                if (!hasSetSelect) {
                    this.select(getEntityType());
                }
            }
        }
        if (Objects.isNull(this.from)) {
            this.from(getEntityType());
        }
        if (Objects.isNull(this.returnType)) {
            this.returnType(getEntityType());
        }
        return this;
    }

    private void checkAndSetMapper(BaseMapper mapper) {
        if (Objects.isNull(this.mapper)) {
            this.mapper = mapper;
            return;
        }
        if (this.mapper == mapper) {
            return;
        }
        throw new RuntimeException(" the mapper is already set, can't use another mapper");
    }

    /**
     * 用create静态方法的 Chain 需要调用一次此方法 用于设置 mapper
     *
     * @param mapper 操作目标实体类的mapper
     * @return 自己
     */
    public QueryChain<T> withMapper(MybatisMapper<?> mapper) {
        this.checkAndSetMapper(mapper);
        return this;
    }

    /**
     * 用create静态方法的 Chain 需要调用一次此方法 用于设置 mapper
     *
     * @param mapper 操作目标实体类的mapper
     * @return 自己
     */
    public QueryChain<T> withMapper(BaseMapper mapper, Class<?> entityType) {
        this.checkAndSetMapper(mapper);
        this.entityType = entityType;
        return this;
    }

    /**
     * 获取单个对象
     *
     * @return 单条记录
     */
    public T get() {
        return get(false);
    }

    /**
     * 获取单个对象
     *
     * @param onlyOne 是否确定只有1条
     * @return 单条记录
     */
    public T get(boolean onlyOne) {
        this.setDefault(false);
        if (onlyOne) {
            //不分页
            this.limit(-1);
        }
        return mapper.get(this);
    }

    /**
     * 获取单个记录的 Optional对象
     *
     * @return Optional
     */
    public Optional<T> getOptional() {
        return getOptional(false);
    }

    /**
     * 获取单个记录的 Optional对象
     *
     * @param onlyOne 是否确定只有1条
     * @return Optional
     */
    public Optional<T> getOptional(boolean onlyOne) {
        return Optional.ofNullable(this.get(onlyOne));
    }

    /**
     * 获取列表
     *
     * @return 结果列表
     */
    public List<T> list() {
        this.setDefault(false);
        return mapper.list(this);
    }

    /**
     * 获取列表
     *
     * @return 游标
     */
    public Cursor<T> cursor() {
        this.setDefault(false);
        return mapper.cursor(this);
    }


    /**
     * 获取条数
     *
     * @return count数
     */
    public Integer count() {
        if (this.select == null) {
            this.selectCountAll();
        }
        this.setDefault(true);
        return mapper.count(this);
    }

    /**
     * 判断是否存在
     *
     * @return 是否存在
     */
    public boolean exists() {
        if (this.select == null) {
            this.select1();
        }
        this.limit(1);
        this.setDefault();
        return mapper.exists(this);
    }

    /**
     * 分页查询
     *
     * @param pager
     * @return 分页结果
     */
    public <P extends IPager<T>> P paging(P pager) {
        this.setDefault();
        return mapper.paging(this, pager);
    }

    /**
     * 将结果转成 map
     *
     * @param mapKey 指定的map的 key属性
     * @param <R>    map的value 的类型
     * @return 结果 map
     */
    public <R> Map<R, T> mapWithKey(GetterFun<T, R> mapKey) {
        this.setDefault();
        return mapper.mapWithKey(LambdaUtil.getName(mapKey), this);
    }

    private <R> void selectFromMapWithGetter(GetterFun<T, R> getter) {
        LambdaUtil.LambdaFieldInfo lambdaFieldInfo = LambdaUtil.getFieldInfo(getter);
        if (lambdaFieldInfo.getType().isAnnotationPresent(Table.class)) {
            this.select($(lambdaFieldInfo.getType(), lambdaFieldInfo.getName()));
        } else if (lambdaFieldInfo.getType().isAnnotationPresent(ResultEntity.class)) {
            ResultInfo resultInfo = ResultInfos.get(lambdaFieldInfo.getType());
            ResultFieldInfo resultFieldInfo = resultInfo.getFieldInfo(lambdaFieldInfo.getType(), lambdaFieldInfo.getName());
            if (resultFieldInfo != null) {
                if (resultFieldInfo instanceof ResultTableFieldInfo) {
                    //select Vo field
                    ResultTableFieldInfo resultTableFieldInfo = (ResultTableFieldInfo) resultFieldInfo;
                    Cmd tableField = $.field(resultTableFieldInfo.getTableInfo().getType(), resultTableFieldInfo.getTableFieldInfo().getField().getName(), resultTableFieldInfo.getStorey());
                    this.select(tableField);
                } else {
                    throw new RuntimeException("包含非实体类引用字段，无法自动select");
                }
            } else {
                //复杂的类 字段
                Field field;
                try {
                    field = lambdaFieldInfo.getType().getDeclaredField(lambdaFieldInfo.getName());
                } catch (NoSuchFieldException e) {
                    throw new RuntimeException(e);
                }
                if (field.isAnnotationPresent(NestedResultEntity.class)) {
                    List<Cmd> list = new ArrayList();
                    SelectClassUtil.buildNestedSelect(this, resultInfo.getNestedResultInfos(), list, true);
                    this.select(list);
                } else {
                    throw new RuntimeException("包含非实体类引用字段，无法自动select");
                }
            }
        }
    }

    private List<NestedResultInfo> getNestedResultFieldInfo(ResultInfo resultInfo, Class clazz) {
        return resultInfo.getNestedResultInfos().stream().filter(i -> i.getFieldInfo().getClazz() == clazz).collect(Collectors.toList());
    }

    /**
     * 自动select mapKey value
     *
     * @param mapKey      map指定的 key
     * @param valueGetter value 的转换器
     * @param <R>         key 的类泛型
     * @param <R2>        value 的类泛型
     */
    private <R, R2> void selectMapWithKeyAndValue(GetterFun<T, R> mapKey, GetterFun<T, R2> valueGetter) {
        this.selectFromMapWithGetter(mapKey);
        this.selectFromMapWithGetter(valueGetter);
    }

    /**
     * 将结果转成map（key value都是简单类型的情况）
     * 缺点：需要额外非基本类型 类接收key value的值（框架内部操作）
     *
     * @param mapKey 指定的map的 key属性
     * @param <R>    map的 key类型
     * @param <R2>   map的 value类型
     * @return map 结果
     */
    public <R, R2> Map<R, R2> mapWithKeyAndValue(GetterFun<T, R> mapKey, GetterFun<T, R2> valueGetter) {
        if (this.select == null || this.select.getSelectField().isEmpty()) {
            this.selectMapWithKeyAndValue(mapKey, valueGetter);
        }

        Map<R, Object> data = (Map<R, Object>) this.mapWithKey(mapKey);
        if (data == null) {
            return null;
        }
        data.entrySet().forEach(entry -> {
            if (entry.getValue() == null) {
                return;
            }
            Object value = valueGetter.apply((T) entry.getValue());
            entry.setValue(value);
        });
        return (Map<R, R2>) data;
    }

    /**
     * 将结果转成 map
     *
     * @param mapKey 指定的 map的key属性
     * @param <K>    map的key
     * @return map 结果
     */
    public <K> Map<K, T> mapWithKey(String mapKey) {
        this.setDefault();
        return mapper.mapWithKey(mapKey, this);
    }

    /**
     * 将结果转成 分组map Key List<T>
     * 注意 key的null值会被过滤
     *
     * @param mapKey 指定的map的 key属性
     * @param <R>    map的key的value 的类型
     * @return 结果 Map<R, List<T>>
     */
    public <R> Map<R, List<T>> mapGroupWithKey(Function<T, R> mapKey) {
        return this.mapGroupWithKey(i -> Objects.nonNull(mapKey.apply(i)), mapKey);
    }

    /**
     * 将结果转成 分组map Key List<T>
     *
     * @param predicate 过滤条件
     * @param mapKey    指定的map的 key属性
     * @param <R>       map的key的value 的类型
     * @return 结果 Map<R, List<T>>
     */
    public <R> Map<R, List<T>> mapGroupWithKey(Predicate<T> predicate, Function<T, R> mapKey) {
        return this.list()
                .stream()
                .filter(predicate)
                .collect(Collectors.groupingBy(mapKey));
    }
}
