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

import cn.xbatis.core.XbatisGlobalConfig;
import cn.xbatis.core.db.reflect.TableFieldInfo;
import cn.xbatis.core.db.reflect.TableInfo;
import cn.xbatis.core.exception.OptimisticLockException;
import cn.xbatis.core.logicDelete.LogicDeleteUtil;
import cn.xbatis.core.mybatis.mapper.BasicMapper;
import cn.xbatis.core.sql.executor.Delete;
import cn.xbatis.core.sql.executor.TableSplitUtil;
import cn.xbatis.core.sql.executor.XbatisTable;
import cn.xbatis.core.sql.util.WhereUtil;
import cn.xbatis.core.util.OptimisticLockUtil;
import db.sql.api.DbModel;
import db.sql.api.DbType;
import db.sql.api.IDbType;
import db.sql.api.cmd.basic.SQL1;
import db.sql.api.impl.cmd.struct.Where;

import java.io.Serializable;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;

public final class DeleteMethodUtil {

    public static int deleteById(BasicMapper basicMapper, TableInfo tableInfo, Serializable id) {
        return delete(basicMapper, tableInfo, WhereUtil.create(tableInfo, w -> WhereUtil.appendIdWhere(w, tableInfo, id)));
    }

    public static int deleteByIds(BasicMapper basicMapper, TableInfo tableInfo, Serializable[] ids) {
        if (ids == null || ids.length == 0) {
            return 0;
        }
        return delete(basicMapper, tableInfo, WhereUtil.create(tableInfo, w -> WhereUtil.appendIdsWhere(w, tableInfo, ids)));
    }

    public static <ID extends Serializable> int deleteByIds(BasicMapper basicMapper, TableInfo tableInfo, Collection<ID> ids) {
        if (ids == null || ids.isEmpty()) {
            return 0;
        }
        return delete(basicMapper, tableInfo, WhereUtil.create(tableInfo, w -> WhereUtil.appendIdsWhere(w, tableInfo, ids)));
    }

    public static <E> int delete(BasicMapper basicMapper, TableInfo tableInfo, E entity) {
        return delete(basicMapper, tableInfo, entity, new HashMap<>());
    }

    public static <E> int delete(BasicMapper basicMapper, TableInfo tableInfo, E entity, Map<String, Object> defaultValueContext) {
        if (Objects.isNull(entity)) {
            return 0;
        }
        if (tableInfo.getIdFieldInfos().isEmpty()) {
            throw new RuntimeException(tableInfo.getType().getName() + " has no id");
        }
        if (tableInfo.getType() != entity.getClass()) {
            throw new IllegalArgumentException();
        }


        Object version = null;
        if (tableInfo.getVersionFieldInfo() != null) {
            version = tableInfo.getVersionFieldInfo().getValue(entity);
            if (version == null) {
                boolean isDeleteById = true;
                if (tableInfo.getIdFieldInfos().isEmpty()) {
                    isDeleteById = false;
                } else {
                    for (TableFieldInfo idFieldInfo : tableInfo.getIdFieldInfos()) {
                        if (idFieldInfo.getValue(entity) == null) {
                            isDeleteById = false;
                            break;
                        }
                    }
                }
                if (isDeleteById) {
                    throw new RuntimeException("Data has no version value");
                }
            }
        }

        int cnt = delete(basicMapper, tableInfo, WhereUtil.create(tableInfo, w -> {
            if (tableInfo.isSplitTable()) {
                XbatisTable table = (XbatisTable) w.getConditionFactory().getCmdFactory().table(tableInfo.getType(), 1);
                if (TableSplitUtil.isNeedSplitHandle(table)) {
                    Object splitValue = tableInfo.getSplitFieldInfo().getValue(entity);
                    if (Objects.isNull(splitValue)) {
                        throw new RuntimeException("entity delete has no split value");
                    }
                    TableSplitUtil.splitHandle(table, splitValue);
                }
            }

            WhereUtil.appendIdWhereWithEntity(w, tableInfo, entity);
            OptimisticLockUtil.appendVersionWhere(w, tableInfo, entity);
        }), defaultValueContext);

        if (cnt == 0 && version != null) {
            throw new OptimisticLockException(entity, "Row was updated or deleted by another transaction");
        }

        return cnt;
    }

    public static <E> int delete(BasicMapper basicMapper, TableInfo tableInfo, Collection<E> list) {
        if (Objects.isNull(list) || list.isEmpty()) {
            return 0;
        }
        int cnt = 0;

        Map<String, Object> defaultValueContext = new HashMap<>();
        for (E entity : list) {
            cnt += delete(basicMapper, tableInfo, entity, defaultValueContext);
            DefaultValueContextUtil.removeNonSameLevelData(defaultValueContext);
        }
        return cnt;
    }

    public static int delete(BasicMapper basicMapper, TableInfo tableInfo, Consumer<Where> consumer) {
        return delete(basicMapper, tableInfo, WhereUtil.create(tableInfo, consumer));
    }

    public static int delete(BasicMapper basicMapper, TableInfo tableInfo, Where where) {
        return delete(basicMapper, tableInfo, where, new HashMap<>());
    }

    public static int delete(BasicMapper basicMapper, TableInfo tableInfo, Where where, Map<String, Object> defaultValueContext) {
        if (!where.hasContent()) {
            throw new RuntimeException("delete has no where condition content");
        }
        if (LogicDeleteUtil.isNeedLogicDelete(tableInfo)) {
            //逻辑删除处理
            return LogicDeleteUtil.logicDelete(basicMapper, tableInfo, where, defaultValueContext);
        }
        Delete delete = new Delete(where);
        delete.delete(tableInfo.getType());
        delete.from(tableInfo.getType());
        return basicMapper.delete(delete);
    }

    public static int deleteAll(BasicMapper basicMapper, TableInfo tableInfo) {
        return delete(basicMapper, tableInfo, where -> where.eq(SQL1.INSTANCE, 1));
    }

    /**
     * TRUNCATE TABLE
     *
     * @param basicMapper
     * @param tableInfo
     * @param cascade
     * @return 影响数量
     */
    public static int truncate(BasicMapper basicMapper, TableInfo tableInfo, boolean cascade) {
        XbatisTable xbatisTable = new XbatisTable(tableInfo);
        XbatisGlobalConfig.getSQLListeners().stream().filter(Objects::nonNull).forEach(listener -> {
            listener.onTruncate(xbatisTable);
        });
        return basicMapper.dbAdapt(selectorCall -> selectorCall.when(DbType.DB2, (dbType) -> {
            return basicMapper.execute("TRUNCATE TABLE " + xbatisTable.getSchemaAndTableName(dbType) + " IMMEDIATE" + buildTruncateCascade(dbType, cascade));
        }).when(DbType.SQLITE, (dbType) -> {
            int cnt = basicMapper.execute("DELETE FROM " + xbatisTable.getSchemaAndTableName(dbType) + buildTruncateCascade(dbType, cascade));
            basicMapper.execute("UPDATE SQLITE_SEQUENCE SET SEQ = 0 WHERE name = '" + xbatisTable.getName() + "'");
            return cnt;
        }).otherwise((dbType) -> {
            return basicMapper.execute("TRUNCATE TABLE " + xbatisTable.getSchemaAndTableName(dbType) + buildTruncateCascade(dbType, cascade));
        }));
    }

    private static String buildTruncateCascade(IDbType dbType, boolean cascade) {
        if (!cascade) {
            return "";
        }
        if (dbType == DbType.PGSQL || dbType.getDbModel() == DbModel.PGSQL) {
            return " CASCADE";
        } else if (dbType == DbType.ORACLE || dbType.getDbModel() == DbModel.ORACLE) {
            return " CASCADE";
        }
        return "";
    }
}
