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

package cn.xbatis.core.db.reflect;

import cn.xbatis.core.util.TypeConvertUtil;
import cn.xbatis.db.annotations.PutEnumValue;
import lombok.Getter;
import org.apache.ibatis.reflection.invoker.SetFieldInvoker;
import org.apache.ibatis.type.TypeHandler;

@Getter
public class PutEnumValueInfo {

    private final FieldInfo fieldInfo;
    private final String fieldName;

    private final String valueColumn;
    private final Class<?> valueType;
    private final SetFieldInvoker writeFieldInvoker;
    private final PutEnumValue annotation;
    private final Object defaultValue;
    private volatile TypeHandler<?> valueTypeHandler;

    public PutEnumValueInfo(FieldInfo fieldInfo, PutEnumValue annotation, Class<?> valueType, String valueColumn, TypeHandler<?> valueTypeHandler) {
        this.fieldInfo = fieldInfo;
        this.fieldName = fieldInfo.getField().getName();
        this.valueType = valueType;
        this.valueColumn = valueColumn;
        this.valueTypeHandler = valueTypeHandler;
        this.writeFieldInvoker = new SetFieldInvoker(fieldInfo.getField());
        this.annotation = annotation;
        if (!annotation.defaultValue().isEmpty()) {
            this.defaultValue = TypeConvertUtil.convert(annotation.defaultValue(), fieldInfo.getFieldType());
        } else {
            this.defaultValue = null;
        }
    }

    public void setValueTypeHandler(TypeHandler<?> valueTypeHandler) {
        this.valueTypeHandler = valueTypeHandler;
    }
}
