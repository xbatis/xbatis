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

package cn.xbatis.core.mybatis.executor.resultset;

import org.apache.ibatis.executor.resultset.ResultSetWrapper;
import org.apache.ibatis.mapping.ResultFlag;
import org.apache.ibatis.mapping.ResultMap;
import org.apache.ibatis.mapping.ResultMapping;
import org.apache.ibatis.session.Configuration;

import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.util.*;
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
        final String key = getMapKey(resultMap, columnPrefix);
        return resultMappingCache.computeIfAbsent(key, k -> {
            return resultMap.getPropertyResultMappings().stream()
                    .map(item -> this.covert(item, columnPrefix))
                    .collect(Collectors.toList());
        });
    }

    public List<MybatisResultMapping> getMybatisConstructorResultMappings(ResultMap resultMap, String columnPrefix) {
        if (resultMap.getConstructorResultMappings().isEmpty()) {
            return Collections.emptyList();
        }
        final String key = "constructor-" + getMapKey(resultMap, columnPrefix);
        return resultMappingCache.computeIfAbsent(key, k -> {
            return resultMap.getConstructorResultMappings().stream()
                    .map(item -> this.covert(item, columnPrefix))
                    .collect(Collectors.toList());
        });
    }

    private MybatisResultMapping covert(ResultMapping item, String columnPrefix) {
        if (item.getColumn() == null) {
            return new MybatisResultMapping(item, null, null, null);
        }
        if (item.getColumn().contains(",")) {
            String[] arr = item.getColumn().split(",");
            String column = null;
            String upperColumn = null;
            for (int i = 0; i < arr.length; i++) {
                column = prependPrefix(arr[i], columnPrefix);
                upperColumn = toUpperCase(column);
                Integer index = columnIndexMap.get(upperColumn);
                if (index != null) {
                    return new MybatisResultMapping(item, column, upperColumn, index);
                }
            }
            return new MybatisResultMapping(item, column, upperColumn, null);
        } else {
            String column = prependPrefix(item.getColumn(), columnPrefix);
            String upperColumn = toUpperCase(column);
            return new MybatisResultMapping(item, column, upperColumn, columnIndexMap.get(upperColumn));
        }
    }

    public List<MybatisResultMapping> getMybatisIdResultMappings(ResultMap resultMap, String columnPrefix) {
        List<ResultMapping> resultMappings = resultMap.getIdResultMappings();
        if (resultMappings.isEmpty()) {
            return Collections.emptyList();
        }
        final String key = "id-" + getMapKey(resultMap, columnPrefix);
        List<MybatisResultMapping> list = resultMappingCache.get(key);
        if (list == null) {
            List<MybatisResultMapping> mybatisResultMappingList = getMybatisResultMappings(resultMap, columnPrefix);
            list = mybatisResultMappingList.stream()
                    .filter(i -> i.getResultMapping().getFlags().contains(ResultFlag.ID))
                    .collect(Collectors.toList());
            if (list.isEmpty()) {
                list = mybatisResultMappingList;
            }
            resultMappingCache.put(key, list);
        }
        return list;
    }
}
