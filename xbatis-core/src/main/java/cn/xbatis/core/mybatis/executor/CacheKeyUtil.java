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

package cn.xbatis.core.mybatis.executor;

import cn.xbatis.core.mybatis.mapper.context.*;
import cn.xbatis.core.sql.executor.chain.DeleteChain;
import cn.xbatis.core.sql.executor.chain.UpdateChain;
import org.apache.ibatis.cache.CacheKey;
import org.apache.ibatis.executor.ExecutorException;
import org.apache.ibatis.mapping.BoundSql;
import org.apache.ibatis.mapping.MappedStatement;
import org.apache.ibatis.mapping.ParameterMapping;
import org.apache.ibatis.mapping.ParameterMode;
import org.apache.ibatis.reflection.MetaObject;
import org.apache.ibatis.session.RowBounds;
import org.apache.ibatis.type.TypeHandlerRegistry;

import java.util.List;

public final class CacheKeyUtil {

    private static void updateAll(CacheKey cacheKey, List<Object> list) {
        for (Object obj : list) {
            cacheKey.update(obj);
        }
    }


    public static CacheKey create(boolean closed, MappedStatement ms, Object parameterObject, RowBounds rowBounds, BoundSql boundSql) {
        if (closed) {
            throw new ExecutorException("Executor was closed.");
        }

        CacheKey cacheKey = new CacheKey();
        if (parameterObject instanceof GetByIdSQLCmdQueryContext) {
            //如果是getById 针对性优化
            GetByIdSQLCmdQueryContext context = (GetByIdSQLCmdQueryContext) parameterObject;
            updateAll(cacheKey, context.getParameters());
            cacheKey.update(context.getExecution().getReturnType());
            cacheKey.update(boundSql.getSql());
            baseCacheKeyUpdate(cacheKey, ms, parameterObject, boundSql);
            return cacheKey;
        }

        Class returnType = null;
        if (parameterObject instanceof SQLCmdQueryContext) {
            SQLCmdQueryContext context = (SQLCmdQueryContext) parameterObject;
            updateAll(cacheKey, context.getParameters());
            returnType = context.getExecution().getReturnType();
            if (context.getExecution().getCallSetOnNulls() != null) {
                cacheKey.update("CallSetOnNulls");
                cacheKey.update(context.getExecution().getCallSetOnNulls());
            }
            if (context.getExecution().getMapUnderscoreToCamelCase() != null) {
                cacheKey.update("MapUnderscoreToCamelCase");
                cacheKey.update(context.getExecution().getMapUnderscoreToCamelCase());
            }
        } else if (parameterObject instanceof ExecuteAndSelectPreparedContext) {
            ExecuteAndSelectPreparedContext context = (ExecuteAndSelectPreparedContext) parameterObject;
            if (context.getParameters() != null) {
                updateAll(cacheKey, context.getParameters());
            }
            returnType = context.getReturnType();
            cacheKey.update(System.currentTimeMillis());
        } else if (parameterObject instanceof SelectPreparedContext) {
            SelectPreparedContext context = (SelectPreparedContext) parameterObject;
            if (context.getParameters() != null) {
                updateAll(cacheKey, context.getParameters());
            }
            returnType = context.getReturnType();
        } else if (parameterObject instanceof SQLCmdUpdateContext) {
            SQLCmdUpdateContext context = (SQLCmdUpdateContext) parameterObject;
            updateAll(cacheKey, context.getParameters());
            if (context.getExecution() instanceof UpdateChain) {
                UpdateChain updateChain = (UpdateChain) context.getExecution();
                returnType = updateChain.getReturnType();
            }
            cacheKey.update(System.currentTimeMillis());
        } else if (parameterObject instanceof SQLCmdDeleteContext) {
            SQLCmdDeleteContext context = (SQLCmdDeleteContext) parameterObject;
            updateAll(cacheKey, context.getParameters());
            if (context.getExecution() instanceof DeleteChain) {
                DeleteChain deleteChain = (DeleteChain) context.getExecution();
                returnType = deleteChain.getReturnType();
            }
            cacheKey.update(System.currentTimeMillis());
        }


        if (rowBounds.getOffset() != RowBounds.NO_ROW_OFFSET || rowBounds.getLimit() != RowBounds.NO_ROW_LIMIT) {
            //绝大多数 不需要
            cacheKey.update(rowBounds.getOffset());
            cacheKey.update(rowBounds.getLimit());
        }

        baseCacheKeyUpdate(cacheKey, ms, parameterObject, boundSql);

        cacheKey.update(ms.getId());

        if (returnType != null) {
            cacheKey.update(returnType);
        }

        cacheKey.update(boundSql.getSql());
        return cacheKey;
    }

    private static void baseCacheKeyUpdate(CacheKey cacheKey, MappedStatement ms, Object parameterObject, BoundSql boundSql) {
        List<ParameterMapping> parameterMappings = boundSql.getParameterMappings();
        TypeHandlerRegistry typeHandlerRegistry = ms.getConfiguration().getTypeHandlerRegistry();
        // mimic DefaultParameterHandler logic
        MetaObject metaObject = null;
        for (ParameterMapping parameterMapping : parameterMappings) {
            if (parameterMapping.getMode() != ParameterMode.OUT) {
                Object value;
                String propertyName = parameterMapping.getProperty();
                if (parameterObject instanceof PreparedParameterContext && propertyName.equals("xbatis")) {
                    continue;
                }
                if (boundSql.hasAdditionalParameter(propertyName)) {
                    value = boundSql.getAdditionalParameter(propertyName);
                } else if (parameterObject == null) {
                    value = null;
                } else if (typeHandlerRegistry.hasTypeHandler(parameterObject.getClass())) {
                    value = parameterObject;
                } else {
                    if (metaObject == null) {
                        metaObject = ms.getConfiguration().newMetaObject(parameterObject);
                    }
                    value = metaObject.getValue(propertyName);
                }
                cacheKey.update(value);
            }
        }

        if (ms.getConfiguration().getEnvironment() != null) {
            // issue #176
            cacheKey.update(ms.getConfiguration().getEnvironment().getId());
        }
    }
}
