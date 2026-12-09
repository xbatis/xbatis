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

package cn.xbatis.core.mybatis.mapper.mappers.utils;

import cn.xbatis.core.db.reflect.TableInfo;
import cn.xbatis.core.mybatis.mapper.BasicMapper;
import cn.xbatis.core.mybatis.mapper.context.GetByIdSQLCmdQueryContext;
import cn.xbatis.core.sql.executor.BaseQuery;
import cn.xbatis.core.sql.executor.XbatisTableField;
import cn.xbatis.core.sql.util.QueryUtil;
import cn.xbatis.core.sql.util.SelectClassUtil;
import cn.xbatis.core.sql.util.WhereUtil;
import cn.xbatis.db.UnknownTypeHandler;
import db.sql.api.Getter;
import db.sql.api.GetterFun;
import db.sql.api.impl.cmd.struct.Where;
import db.sql.api.tookit.LambdaUtil;
import org.apache.ibatis.session.RowBounds;

import java.io.Serializable;
import java.util.function.Consumer;

public final class GetMethodUtil {

    public static <T> T getById(BasicMapper basicMapper, TableInfo tableInfo, Serializable id) {
        Where where = WhereUtil.create(tableInfo, w -> WhereUtil.appendIdWhere(w, tableInfo, id));
        BaseQuery<?, T> query = QueryUtil.buildNoOptimizationQuery(tableInfo, where, q -> {
            q.select(tableInfo.getSelectCmd());
            q.from(tableInfo.getType());
            q.setReturnType(tableInfo.getType());
        });
        return basicMapper.$getById(new GetByIdSQLCmdQueryContext(query), new RowBounds(0, 2));
    }

    public static <T> T getById(BasicMapper basicMapper, TableInfo tableInfo, Serializable id, Getter<T>[] selectFields) {
        Where where = WhereUtil.create(tableInfo, w -> WhereUtil.appendIdWhere(w, tableInfo, id));
        BaseQuery<?, T> query = QueryUtil.buildNoOptimizationQuery(tableInfo, where, q -> {
            if (selectFields == null || selectFields.length == 0) {
                q.select(tableInfo.getSelectCmd());
            }
            QueryUtil.fillQueryDefault(q, tableInfo, selectFields);
        });
        return basicMapper.$getById(new GetByIdSQLCmdQueryContext(query), new RowBounds(0, 2));
    }

    public static <T> T getById(BasicMapper basicMapper, TableInfo tableInfo, Class<T> targetType, Serializable id) {
        if (tableInfo.getType() == targetType) {
            return getById(basicMapper, tableInfo, id);
        }

        Where where = WhereUtil.create(tableInfo, w -> WhereUtil.appendIdWhere(w, tableInfo, id));
        BaseQuery<?, T> query = QueryUtil.buildNoOptimizationQuery(tableInfo, where, q -> {
            SelectClassUtil.select(q, targetType);
            QueryUtil.fillQueryDefault(q, tableInfo);
            q.setReturnType(targetType);
        });
        return basicMapper.$getById(new GetByIdSQLCmdQueryContext(query), new RowBounds(0, 2));
    }

    public static <T, V> V getValueById(BasicMapper basicMapper, TableInfo tableInfo, Serializable id, GetterFun<T, V> getter) {
        Where where = WhereUtil.create(tableInfo, w -> WhereUtil.appendIdWhere(w, tableInfo, id));
        LambdaUtil.LambdaFieldInfo<T> fieldInfo = LambdaUtil.getFieldInfo(getter);
        BaseQuery<?, T> query = QueryUtil.buildNoOptimizationQuery(tableInfo, where, q -> {
            XbatisTableField tableField = (XbatisTableField) q.$(fieldInfo.getType(), fieldInfo.getName());
            q.select(tableField);
            QueryUtil.fillQueryDefault(q, tableInfo);
            //如果没设置type handler，则返回字段的类型，否则返回是实体类
            if (UnknownTypeHandler.isUnknownTypeHandler(tableField.getTableFieldInfo().getTableFieldAnnotation().typeHandler())) {
                q.setReturnType(tableField.getTableFieldInfo().getFieldInfo().getFinalClass());
            } else {
                q.setReturnType(fieldInfo.getType());
            }
        });
        Object value = basicMapper.$getById(new GetByIdSQLCmdQueryContext(query), new RowBounds(0, 2));
        if (query.getReturnType() == fieldInfo.getType()) {
            return getter.apply((T) value);
        }
        return (V) value;
    }

    public static <T> T get(BasicMapper basicMapper, TableInfo tableInfo, Where where, Getter<T>[] selectFields) {
        return basicMapper.get(QueryUtil.buildNoOptimizationQuery(tableInfo, where, q -> QueryUtil.fillQueryDefault(q, tableInfo, selectFields)));
    }

    public static <T> T get(BasicMapper basicMapper, TableInfo tableInfo, Consumer<Where> consumer) {
        return get(basicMapper, tableInfo, WhereUtil.create(tableInfo, consumer), null);
    }

    public static <T> T get(BasicMapper basicMapper, TableInfo tableInfo, Consumer<Where> consumer, Getter<T>[] selectFields) {
        return basicMapper.get(QueryUtil.buildNoOptimizationQuery(tableInfo, WhereUtil.create(tableInfo, consumer),
                q -> QueryUtil.fillQueryDefault(q, tableInfo, selectFields)));
    }

}
