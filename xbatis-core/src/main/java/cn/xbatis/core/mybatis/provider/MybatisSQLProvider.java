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

package cn.xbatis.core.mybatis.provider;


import cn.xbatis.core.db.reflect.ResultInfos;
import cn.xbatis.core.mybatis.mapper.context.*;
import cn.xbatis.core.sql.executor.BaseQuery;
import cn.xbatis.core.sql.executor.chain.DeleteChain;
import cn.xbatis.core.sql.executor.chain.UpdateChain;
import cn.xbatis.db.annotations.ResultEntity;
import db.sql.api.DbType;
import db.sql.api.IDbType;

import java.util.Objects;

public class MybatisSQLProvider {
    public static final String SAVE_NAME = "save";
    public static final String UPDATE_NAME = "update";
    public static final String UPDATE_AND_RETURNING_NAME = "updateAndReturning";
    public static final String DELETE_NAME = "delete";
    public static final String DELETE_AND_RETURNING_NAME = "deleteAndReturning";
    public static final String QUERY_NAME = "cmdQuery";
    public static final String GET_QUERY_NAME = "getCmdQuery";
    public static final String GET_BY_ID_QUERY_NAME = "getByIdCmdQuery";
    public static final String COUNT_NAME = "cmdCount";
    public static final String QUERY_COUNT_NAME = "countFromQuery";

    private MybatisSQLProvider() {

    }

    public static String save(BaseSQLCmdContext insertContext, IDbType dbType) {
        insertContext.setDbType(dbType);
        return insertContext.sql(dbType);
    }

    public static String update(SQLCmdUpdateContext updateContext, IDbType dbType) {
        updateContext.setDbType(dbType);
        String sql = updateContext.sql(dbType);
        db.sql.api.impl.cmd.struct.Where where = updateContext.getExecution().getWhere();
        if (where == null || (!where.hasContent() && !where.extConditionChain().hasContent())) {
            throw new RuntimeException("update has no where condition content");
        }
        return sql;
    }

    public static String updateAndReturning(SQLCmdUpdateContext updateContext, IDbType dbType) {
        String sql = update(updateContext, dbType);
        handlerPrefixMapping(updateContext);
        return sql;
    }

    public static String deleteAndReturning(SQLCmdDeleteContext deleteContext, IDbType dbType) {
        String sql = delete(deleteContext, dbType);
        handlerPrefixMapping(deleteContext);
        return sql;
    }


    public static String delete(SQLCmdDeleteContext deleteContext, IDbType dbType) {
        deleteContext.setDbType(dbType);
        String sql = deleteContext.sql(dbType);
        db.sql.api.impl.cmd.struct.Where where = deleteContext.getExecution().getWhere();
        if (where == null || !where.hasContent()) {
            throw new RuntimeException("delete has no where condition content");
        }
        return sql;
    }

    /**
     * 处理前缀映射
     *
     * @param queryContext
     */
    private static void handlerPrefixMapping(SQLCmdQueryContext queryContext) {
        BaseQuery query = queryContext.getExecution();
        if (Objects.nonNull(query.getReturnType())) {
            TablePrefixUtil.prefixMapping(query.$(), query.getReturnType());
        }
    }

    /**
     * 处理前缀映射
     *
     * @param updateContext
     */
    private static void handlerPrefixMapping(SQLCmdUpdateContext updateContext) {
        UpdateChain update = (UpdateChain) updateContext.getExecution();
        if (Objects.nonNull(update.getReturnType())) {
            TablePrefixUtil.prefixMapping(update.$(), update.getReturnType());
        }
    }

    /**
     * 处理前缀映射
     *
     * @param deleteContext
     */
    private static void handlerPrefixMapping(SQLCmdDeleteContext deleteContext) {
        DeleteChain update = (DeleteChain) deleteContext.getExecution();
        if (Objects.nonNull(update.getReturnType())) {
            TablePrefixUtil.prefixMapping(update.$(), update.getReturnType());
        }
    }


    public static String countFromQuery(SQLCmdCountFromQueryContext queryContext, IDbType dbType) {
        queryContext.setDbType(dbType);
        return queryContext.sql(dbType);
    }

    public static String cmdQuery(SQLCmdQueryContext queryContext, IDbType dbType) {
        queryContext.setDbType(dbType);
        handlerPrefixMapping(queryContext);
        return queryContext.sql(dbType);
    }

    public static String getByIdCmdQuery(SQLCmdQueryContext queryContext, IDbType dbType) {
        queryContext.setDbType(dbType);
        return queryContext.sql(dbType);
    }

    public static String getCmdQuery(SQLCmdQueryContext queryContext, IDbType dbType) {
        //SQL_SERVER 需要order by 才能分页 所以不加
        if (dbType != DbType.SQL_SERVER) {
            if (dbType == DbType.ORACLE) {
                // oracle for update share 不支持分页
                if (queryContext.getExecution().getForUpdate() != null || queryContext.getExecution().getForShare() != null) {
                    return cmdQuery(queryContext, dbType);
                }
            }
            if (Objects.isNull(queryContext.getExecution().getLimit())) {
                // 没有join 或 有join没有内嵌类 是添加 limit 2
                if (queryContext.getExecution().getReturnType() != null && queryContext.getExecution().getJoins() != null) {
                    if (queryContext.getExecution().getReturnType().isAnnotationPresent(ResultEntity.class)) {
                        if (!ResultInfos.get(queryContext.getExecution().getReturnType()).getNestedResultInfos().isEmpty()) {
                            return cmdQuery(queryContext, dbType);
                        }
                    }
                }
                queryContext.getExecution().limit(2);
            }
        }
        return cmdQuery(queryContext, dbType);
    }

    public static String cmdCount(SQLCmdCountQueryContext queryContext, IDbType dbType) {
        queryContext.setDbType(dbType);
        return queryContext.sql(dbType);
    }
}
