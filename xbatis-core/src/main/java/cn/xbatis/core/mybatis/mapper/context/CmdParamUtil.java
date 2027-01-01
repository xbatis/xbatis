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

package cn.xbatis.core.mybatis.mapper.context;

import cn.xbatis.core.db.reflect.ModelFieldInfo;
import cn.xbatis.core.db.reflect.TableFieldInfo;
import cn.xbatis.db.annotations.TableField;
import db.sql.api.Cmd;
import db.sql.api.cmd.CmdConvert;
import db.sql.api.impl.cmd.basic.BasicValue;
import org.apache.ibatis.type.JdbcType;
import org.apache.ibatis.type.TypeHandler;

import java.util.function.Supplier;

public final class CmdParamUtil {

    public static Cmd build(TableFieldInfo tableFieldInfo, Object value) {
        if (value == null) {
            return new BasicValue(null);
        }
        TableField tableField = tableFieldInfo.getTableFieldAnnotation();
        return build(tableFieldInfo.getFieldInfo().getTypeClass(), tableFieldInfo.getTypeHandler(), tableField.jdbcType(), value);
    }

    public static Cmd build(ModelFieldInfo modelFieldInfo, Object value) {
        if (value == null) {
            return new BasicValue(null);
        }
        if (!modelFieldInfo.getTableFieldInfo().getFieldInfo().getTypeClass().isAssignableFrom(modelFieldInfo.getFieldInfo().getTypeClass())) {
            return new BasicValue(value);
        }
        TableField tableField = modelFieldInfo.getTableFieldInfo().getTableFieldAnnotation();
        return build(modelFieldInfo.getFieldInfo().getTypeClass(), modelFieldInfo.getTableFieldInfo().getTypeHandler(), tableField.jdbcType(), value);
    }

    public static Cmd build(Class targetType, TypeHandler typeHandler, JdbcType jdbcType, Object value) {
        if (value == null) {
            return new BasicValue(null);
        }
        if (value instanceof Supplier) {
            return build(targetType, typeHandler, jdbcType, ((Supplier) value).get());
        }
        if (value instanceof Cmd) {
            return (Cmd) value;
        } else if (value instanceof CmdConvert) {
            return ((CmdConvert) value).convert();
        }
        if (!targetType.isAssignableFrom(value.getClass())) {
            return new BasicValue(value);
        }
        if (typeHandler == null && (jdbcType == null || jdbcType == JdbcType.UNDEFINED)) {
            return new BasicValue(value);
        }

        return new BasicValue(MybatisParameter.create(value, typeHandler, jdbcType));
    }
}
