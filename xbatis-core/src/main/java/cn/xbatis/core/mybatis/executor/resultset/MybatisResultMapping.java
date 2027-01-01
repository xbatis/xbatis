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
