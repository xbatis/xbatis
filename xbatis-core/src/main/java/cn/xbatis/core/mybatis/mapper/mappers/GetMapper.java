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

package cn.xbatis.core.mybatis.mapper.mappers;

import cn.xbatis.core.mybatis.mapper.mappers.utils.GetMethodUtil;
import db.sql.api.Getter;
import db.sql.api.GetterFun;
import db.sql.api.impl.cmd.struct.Where;

import java.io.Serializable;
import java.util.Optional;
import java.util.function.Consumer;

public interface GetMapper<T> extends BaseMapper<T> {

    /**
     * 根据ID查询
     *
     * @param id ID
     * @return 单个Optional 的当前实体类记录
     */
    default <ID extends Serializable> Optional<T> getOptionalById(ID id) {
        return Optional.ofNullable(getById(id));
    }

    /**
     * 根据ID查询
     *
     * @param id ID
     * @return 单个当前实体类
     */
    default <ID extends Serializable> T getById(ID id) {
        return GetMethodUtil.getById(getBasicMapper(), getTableInfo(), id);
    }

    /**
     * 根据ID查询，只返回指定列
     *
     * @param id           ID
     * @param selectFields select列
     * @return 单个当前实体类
     */
    default <ID extends Serializable> T getById(ID id, Getter<T>... selectFields) {
        return GetMethodUtil.getById(getBasicMapper(), getTableInfo(), id, selectFields);
    }

    /**
     * 根据ID查询，指定目标类型
     *
     * @param targetType 目标类
     * @param id         ID
     * @return 单个目标类型的 Optional
     */
    default <T, ID extends Serializable> Optional<T> getOptionalById(Class<T> targetType, ID id) {
        return Optional.ofNullable(getById(targetType, id));
    }

    /**
     * 根据ID查询，指定目标类型
     *
     * @param targetType 目标类
     * @param id         ID
     * @return 单个目标类型
     */
    default <T, ID extends Serializable> T getById(Class<T> targetType, ID id) {
        return GetMethodUtil.getById(getBasicMapper(), getTableInfo(), targetType, id);
    }

    /**
     * 根据ID查询，指定字段的值
     *
     * @param id
     * @param getter 返回字段对应的值
     * @param <V>
     * @return 指定字段的值
     */
    default <V, ID extends Serializable> V getValueById(ID id, GetterFun<T, V> getter) {
        return GetMethodUtil.getValueById(getBasicMapper(), getTableInfo(), id, getter);
    }

    /**
     * 单个查询
     *
     * @param consumer where consumer
     * @return 单个当前实体
     */
    default T get(Consumer<Where> consumer) {
        return this.get(consumer, (Getter<T>[]) null);
    }

    /**
     * 单个查询
     *
     * @param consumer     where consumer
     * @param selectFields select列
     * @return 单个当前实体
     */
    default T get(Consumer<Where> consumer, Getter<T>... selectFields) {
        return GetMethodUtil.get(getBasicMapper(), getTableInfo(), consumer, selectFields);
    }

    /**
     * 单个查询
     *
     * @param where where
     * @return 单个当前实体
     */
    default T get(Where where) {
        return get(where, (Getter<T>[]) null);
    }

    /**
     * 单个查询
     *
     * @param where        where
     * @param selectFields select列
     * @return 单个当前实体
     */
    default T get(Where where, Getter<T>... selectFields) {
        return GetMethodUtil.get(getBasicMapper(), getTableInfo(), where, selectFields);
    }
}
