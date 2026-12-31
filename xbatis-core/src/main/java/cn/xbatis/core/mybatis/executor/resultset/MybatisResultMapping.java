package cn.xbatis.core.mybatis.executor.resultset;

import org.apache.ibatis.mapping.ResultMapping;
import org.apache.ibatis.type.TypeHandler;

public class MybatisResultMapping {

    private final ResultMapping resultMapping;

    private final String column;

    private final String upperColumn;

    private final Integer columnIndex;

    private TypeHandler<?> typeHandler;


    public MybatisResultMapping(ResultMapping resultMapping, String column, String upperColumn, Integer columnIndex) {
        this.resultMapping = resultMapping;
        this.column = column;
        this.upperColumn = upperColumn;
        this.columnIndex = columnIndex;
        this.typeHandler = resultMapping.getTypeHandler();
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

    public TypeHandler<?> getTypeHandler() {
        return typeHandler;
    }

    public void setTypeHandler(TypeHandler<?> typeHandler) {
        this.typeHandler = typeHandler;
    }
}
