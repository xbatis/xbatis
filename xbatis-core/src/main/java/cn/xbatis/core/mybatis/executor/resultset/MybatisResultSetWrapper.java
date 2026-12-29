package cn.xbatis.core.mybatis.executor.resultset;

import org.apache.ibatis.executor.resultset.ResultSetWrapper;
import org.apache.ibatis.mapping.ResultMap;
import org.apache.ibatis.session.Configuration;

import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

public class MybatisResultSetWrapper extends ResultSetWrapper {

    protected final Map<String, String> upperCaseColumnCache = new HashMap<>();
    protected final Map<String, List<MybatisResultMapping>> resultMappingCache = new HashMap<>();
    private final Map<String, Integer> columnIndexMap = new HashMap<>();

    public MybatisResultSetWrapper(ResultSet rs, Configuration configuration) throws SQLException {
        super(rs, configuration);
        ResultSetMetaData metaData = rs.getMetaData();
        int columnCount = metaData.getColumnCount();
        for (int i = 1; i <= columnCount; i++) {
            String columnLabel = metaData.getColumnLabel(i);
            if (columnLabel != null) {
                columnIndexMap.putIfAbsent(toUpperCase(columnLabel), i);
            } else {
                columnIndexMap.putIfAbsent(toUpperCase(metaData.getColumnName(i)), i);
            }
        }
    }

    public String toUpperCase(String column) {
        if (column == null || column.isEmpty()) {
            return column;
        }
        return upperCaseColumnCache.computeIfAbsent(column, k -> k.toUpperCase(Locale.ENGLISH));
    }

    private String getMapKey(ResultMap resultMap, String columnPrefix) {
        return resultMap.getId() + ":" + columnPrefix;
    }

    protected String prependPrefix(String columnName, String prefix) {
        if (columnName == null || columnName.isEmpty() || prefix == null || prefix.isEmpty()) {
            return columnName;
        }
        return prefix + columnName;
    }

    public Integer getColumnIndex(String upperColumnName) {
        return columnIndexMap.get(upperColumnName);
    }

    public List<MybatisResultMapping> getMybatisResultMappings(ResultMap resultMap, String columnPrefix) {
        final String upperColumnPrefix = columnPrefix == null ? null : toUpperCase(columnPrefix);
        final String ss = getMapKey(resultMap, columnPrefix);
        return resultMappingCache.computeIfAbsent(ss, k -> {
            return resultMap.getPropertyResultMappings().stream()
                    .map(i -> {
                        String column = prependPrefix(i.getColumn(), upperColumnPrefix);
                        String upperColumn = toUpperCase(column);
                        return new MybatisResultMapping(i, column, upperColumn, columnIndexMap.get(upperColumn));
                    })
                    .collect(Collectors.toList());
        });
    }

    public List<MybatisResultMapping> getMybatisConstructorResultMappings(ResultMap resultMap, String columnPrefix) {
        final String upperColumnPrefix = columnPrefix == null ? null : toUpperCase(columnPrefix);
        final String ss = "constructor-" + getMapKey(resultMap, columnPrefix);
        return resultMappingCache.computeIfAbsent(ss, k -> {
            return resultMap.getConstructorResultMappings().stream()
                    .map(i -> {
                        String column = prependPrefix(i.getColumn(), upperColumnPrefix);
                        String upperColumn = toUpperCase(column);
                        return new MybatisResultMapping(i, column, upperColumn, columnIndexMap.get(upperColumn));
                    })
                    .collect(Collectors.toList());
        });
    }
}
