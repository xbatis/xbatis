package cn.xbatis.core.sql;

import cn.xbatis.core.db.reflect.TableFieldInfo;
import cn.xbatis.core.db.reflect.TableInfo;
import db.sql.api.Cmd;
import db.sql.api.IDbType;
import db.sql.api.SqlBuilderContext;
import db.sql.api.impl.tookit.SqlConst;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class EntityDefaultSelectColumns implements Cmd{

    private final TableInfo tableInfo;

    private Map<IDbType, StringBuilder> selectColumnsMap = new ConcurrentHashMap<>();

    public EntityDefaultSelectColumns(TableInfo tableInfo) {
        this.tableInfo = tableInfo;
    }

    @Override
    public StringBuilder sql(Cmd module, Cmd parent, SqlBuilderContext context, StringBuilder sqlBuilder) {
        StringBuilder selectColumns = selectColumnsMap.computeIfAbsent(context.getDbType(), key -> {
            StringBuilder select = new StringBuilder();
            for (TableFieldInfo tableFieldInfo : tableInfo.getTableFieldInfos()) {
                if (tableFieldInfo.getTableFieldAnnotation().select() && tableFieldInfo.isExists()) {
                    select.append(context.getDbType().wrap(tableFieldInfo.getColumnName()));
                    select.append(SqlConst.DELIMITER);
                }
            }
            return select;
        });

        selectColumns.deleteCharAt(selectColumns.length() - 1);

        sqlBuilder.append(SqlConst.BLANK).append(selectColumns);
        return sqlBuilder;
    }

    @Override
    public boolean contain(Cmd cmd) {
        return false;
    }
}
