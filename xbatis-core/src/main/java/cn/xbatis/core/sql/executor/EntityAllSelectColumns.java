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

package cn.xbatis.core.sql.executor;

import cn.xbatis.core.db.reflect.TableFieldInfo;
import cn.xbatis.core.db.reflect.TableInfo;
import db.sql.api.Cmd;
import db.sql.api.IDbType;
import db.sql.api.SqlBuilderContext;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class EntityAllSelectColumns implements Cmd {

    private final TableInfo tableInfo;

    private final Map<IDbType, String> columnsMap = new ConcurrentHashMap<>();

    public EntityAllSelectColumns(TableInfo tableInfo) {
        this.tableInfo = tableInfo;
    }

    @Override
    public StringBuilder sql(Cmd module, Cmd parent, SqlBuilderContext context, StringBuilder sqlBuilder) {
        String columns = columnsMap.computeIfAbsent(context.getDbType(), key -> {
            StringBuilder sql = new StringBuilder(100);
            for (TableFieldInfo tableFieldInfo : tableInfo.getTableFieldInfos()) {
                if (tableFieldInfo.getTableFieldAnnotation().select() && tableFieldInfo.getTableFieldAnnotation().exists()) {
                    sql.append("t.").append(key.wrap(tableFieldInfo.getColumnName())).append(",");
                }
            }
            if (sql.length() > 0) {
                sql.deleteCharAt(sql.length() - 1);
            }
            return sql.toString();
        });
        sqlBuilder.append(columns);
        return sqlBuilder;
    }

    @Override
    public boolean contain(Cmd cmd) {
        return false;
    }
}
