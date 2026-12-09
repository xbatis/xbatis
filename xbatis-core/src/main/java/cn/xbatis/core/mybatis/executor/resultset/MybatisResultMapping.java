package cn.xbatis.core.mybatis.executor.resultset;

import org.apache.ibatis.mapping.ResultMapping;

public class MybatisResultMapping {

    private final ResultMapping resultMapping;

    private final String column;

    private final String upperColumn;

    private final Integer columnIndex;


    public MybatisResultMapping(ResultMapping resultMapping, String column, String upperColumn, Integer columnIndex) {
        this.resultMapping = resultMapping;
        this.column = column;
        this.upperColumn = upperColumn;
        this.columnIndex = columnIndex;
    }

    public Integer getColumnIndex() {
        return columnIndex;
    }

    public ResultMapping getResultMapping() {
        return resultMapping;
    }

    public String getColumn() {
        return column;
    }

    public String getUpperColumn() {
        return upperColumn;
    }
}
