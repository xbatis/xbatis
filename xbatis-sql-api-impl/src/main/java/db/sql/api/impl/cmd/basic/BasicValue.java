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


import db.sql.api.Cmd;
import db.sql.api.DbType;
import db.sql.api.SQLMode;
import db.sql.api.SqlBuilderContext;
import db.sql.api.cmd.LikeMode;
import db.sql.api.cmd.struct.query.ISelect;
import db.sql.api.impl.cmd.condition.Like;
import db.sql.api.impl.cmd.dbFun.Concat;
import db.sql.api.impl.cmd.dbFun.ConcatWs;
import db.sql.api.impl.cmd.struct.query.Select;
import db.sql.api.impl.tookit.SqlConst;
import db.sql.api.tookit.CmdUtils;

import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.time.chrono.ChronoLocalDate;
import java.util.Date;
import java.util.Objects;
import java.util.function.Supplier;

public class BasicValue extends AbstractField<BasicValue> {

    private Object value;

    public BasicValue(Object value) {
        this.value = value;
    }

    private static boolean isNumber(Object value) {
        return value instanceof Number;
    }

    public Object getValue() {
        return value;
    }

    public void setValue(Object value) {
        this.value = value;
    }

    public Object getFinalValue() {
        Object originValue = value;
        if (value instanceof ValueWrap) {
            originValue = ((ValueWrap) value).getOriginValue();
        } else if (value instanceof Supplier) {
            originValue = ((Supplier<?>) value).get();
        }
        return originValue;
    }

    @Override
    public StringBuilder sql(Cmd module, Cmd parent, SqlBuilderContext context, StringBuilder sqlBuilder) {
        Object originValue = this.getFinalValue();
        if (originValue == null) {
            throw new IllegalArgumentException("BasicValue's value is null");
        }

        if (originValue instanceof String && parent instanceof Like && ((Like) parent).getMode() != LikeMode.NONE) {
            originValue = originValue.toString().replaceAll("%", "\\\\%").replaceAll("_", "\\\\_");
        } else if (parent instanceof Concat || parent instanceof Like || parent instanceof ConcatWs) {
            originValue = originValue.toString();
        }

        if (context.getSqlMode() == SQLMode.PRINT) {
            if (originValue instanceof Number) {
                sqlBuilder.append(originValue);
            } else {
                if (originValue instanceof Date) {
                    originValue = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format((Date) originValue);
                }
                sqlBuilder.append(SqlConst.SINGLE_QUOT).append(originValue.toString().replaceAll("\\'", "\\\\'")).append(SqlConst.SINGLE_QUOT);
            }
        } else {
            if (module instanceof ISelect && context.getDbType() == DbType.DB2) {
                String castType;
                if (originValue instanceof Date || originValue instanceof ChronoLocalDate) {
                    castType = "DATE";
                } else if (originValue instanceof Byte || originValue instanceof Short) {
                    castType = "SMALLINT";
                } else if (originValue instanceof Integer) {
                    castType = "INTEGER";
                } else if (originValue instanceof Long) {
                    castType = "BIGINT";
                } else if (originValue instanceof Float || originValue instanceof Double || originValue instanceof BigDecimal) {
                    castType = "DECIMAL(20,6)";
                } else if (originValue instanceof Boolean) {
                    castType = "BOOLEAN";
                } else {
                    castType = "VARCHAR";
                }
                sqlBuilder.append("CAST(").append(context.addParam(value instanceof SQLWrapperParameter ? value : originValue)).append(" AS " + castType + ")");
            } else {
                sqlBuilder.append(context.addParam(value instanceof SQLWrapperParameter ? value : originValue));
            }
        }

        if (parent instanceof Select) {
            if (Objects.nonNull(this.getAlias())) {
                sqlBuilder.append(SqlConst.AS(context.getDbType())).append(this.getAlias());
            }
        }

        return sqlBuilder;
    }

    @Override
    public boolean contain(Cmd cmd) {
        return CmdUtils.contain(cmd, this.value);
    }
}
