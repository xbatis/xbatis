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

package db.sql.api.impl.cmd.basic;

import java.math.BigDecimal;
import java.time.chrono.ChronoLocalDate;
import java.util.Date;

public final class DB2ValueTypeUtil {

    public static String getValueType(Object value) {
        if (value == null) {
            return null;
        }
        String castType;
        if (value instanceof Date || value instanceof ChronoLocalDate) {
            castType = "DATE";
        } else if (value instanceof Byte || value instanceof Short) {
            castType = "SMALLINT";
        } else if (value instanceof Integer) {
            castType = "INTEGER";
        } else if (value instanceof Long) {
            castType = "BIGINT";
        } else if (value instanceof Float || value instanceof Double || value instanceof BigDecimal) {
            castType = "DECIMAL(20,6)";
        } else if (value instanceof Boolean) {
            castType = "BOOLEAN";
        } else {
            castType = "VARCHAR";
        }
        return castType;
    }
}
