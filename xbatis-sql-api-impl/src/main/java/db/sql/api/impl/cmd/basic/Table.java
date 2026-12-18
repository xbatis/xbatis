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

package db.sql.api.impl.cmd.basic;


import cn.xbatis.db.DatabaseCaseRule;
import db.sql.api.*;
import db.sql.api.cmd.basic.IDataset;
import db.sql.api.cmd.basic.ITable;
import db.sql.api.impl.SQLConfig;
import db.sql.api.impl.cmd.executor.AbstractQuery;
import db.sql.api.impl.cmd.struct.From;
import db.sql.api.impl.cmd.struct.Join;
import db.sql.api.impl.tookit.SqlConst;
import db.sql.api.tookit.LambdaUtil;

import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

public class Table implements ITable<Table, TableField>, IDataset<Table, TableField> {

    protected String alias;

    protected String prefix;

    protected String schema;

    protected String name;

    protected String[] ids;

    protected Set<String> idsSet;

    protected String forceIndex;

    protected Class<?> entity;

    protected int storey;

    public Table(String name) {
        this.name = name;
    }

    public Table(String name, String alias) {
        this(name);
        this.alias = alias;
    }

    public Table(String name, String[] ids, String alias) {
        this(name);
        this.alias = alias;
        this.ids = ids;
    }

    @Override
    public TableField $(String name) {
        return new TableField(this, name);
    }

    @Override
    public String getSchemaAndTableName(IDbType dbType) {
        return appendSchemaAndTableName(dbType, new StringBuilder()).toString();
    }

    public StringBuilder appendSchemaAndTableName(IDbType dbType, StringBuilder sb) {
        if (schema != null && !schema.isEmpty()) {
            sb.append(getSchema(dbType)).append(SqlConst.DOT);
        }
        sb.append(getName(dbType));
        return sb;
    }

    @Override
    public String getName() {
        return name;
    }

    public Table setName(String name) {
        this.name = name;
        return this;
    }

    @Override
    public String getName(IDbType dbType) {
        DatabaseCaseRule databaseCaseRule = SQLConfig.getDatabaseCaseRule(dbType);
        if (databaseCaseRule == null || databaseCaseRule == DatabaseCaseRule.DEFAULT) {
            databaseCaseRule = SQLConfig.getDatabaseCaseRule();
        }
        return dbType.wrap(databaseCaseRule.convert(this.getName()));
    }

    @Override
    public String getSchema() {
        return schema;
    }

    public Table setSchema(String schema) {
        this.schema = schema;
        return this;
    }

    @Override
    public String getSchema(IDbType dbType) {
        DatabaseCaseRule databaseCaseRule = SQLConfig.getDatabaseCaseRule(dbType);
        if (databaseCaseRule == null || databaseCaseRule == DatabaseCaseRule.DEFAULT) {
            databaseCaseRule = SQLConfig.getDatabaseCaseRule();
        }
        return dbType.wrap(databaseCaseRule.convert(getSchema()));
    }

    @Override
    public String getAlias() {
        return alias;
    }

    public Table setAlias(String alias) {
        return as(alias);
    }

    public Table as(String alias) {
        this.alias = alias;
        return this;
    }

    public String getPrefix() {
        return prefix;
    }

    public Table setPrefix(String prefix) {
        this.prefix = prefix;
        return this;
    }

    public boolean isSameTable(ITable table) {
        return Objects.equals(this.getSchema(), table.getSchema()) && Objects.equals(this.getName(), table.getName());
    }

    @Override
    public StringBuilder sql(Cmd module, Cmd parent, SqlBuilderContext context, StringBuilder sqlBuilder) {
        this.appendSchemaAndTableName(context.getDbType(), sqlBuilder);
        if (getAlias() != null) {
            sqlBuilder.append(SqlConst.BLANK).append(getAlias());
        }
        if (parent instanceof From || parent instanceof Join) {
            if (Objects.nonNull(forceIndex) && !SqlConst.S_EMPTY.equals(forceIndex)) {
                sqlBuilder.append(SqlConst.FORCE_INDEX(context.getDbType(), forceIndex));
            }
        }

        if (context.getDbType() == DbType.SQL_SERVER && module instanceof AbstractQuery) {
            AbstractQuery abstractQuery = (AbstractQuery) module;
            if (abstractQuery.getForUpdate() != null) {
                abstractQuery.getForUpdate().buildSQLServerForUpdate(module, parent, sqlBuilder);
            }
            if (abstractQuery.getForShare() != null) {
                abstractQuery.getForShare().buildSQLServerForShare(module, parent, sqlBuilder);
            }
        }
        return sqlBuilder;
    }

    @Override
    public boolean contain(Cmd cmd) {
        return false;
    }

    public Table forceIndex(String forceIndex) {
        this.forceIndex = forceIndex;
        return this;
    }

    @Override
    public <E> TableField $(Getter<E> column) {
        return this.$(LambdaUtil.getName(column));
    }

    public String[] getIds() {
        return ids;
    }

    public boolean isId(String column) {
        if (this.ids == null || this.ids.length == 0) {
            return false;
        }
        if (idsSet == null) {
            this.idsSet = new HashSet<>();
            for (String id : this.ids) {
                this.idsSet.add(id);
            }
        }
        return this.idsSet.contains(column);
    }

    public int getStorey() {
        return storey;
    }

    public Table setStorey(int storey) {
        this.storey = storey;
        return this;
    }

    public Class<?> getEntity() {
        return entity;
    }

    public Table setEntity(Class<?> entity) {
        this.entity = entity;
        return this;
    }
}
