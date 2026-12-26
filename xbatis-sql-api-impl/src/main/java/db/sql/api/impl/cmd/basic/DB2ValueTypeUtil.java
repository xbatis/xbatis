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
