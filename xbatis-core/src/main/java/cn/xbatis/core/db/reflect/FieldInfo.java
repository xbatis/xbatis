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

import cn.xbatis.core.util.FieldUtil;
import lombok.Data;
import org.apache.ibatis.reflection.TypeParameterResolver;

import java.lang.reflect.Field;
import java.lang.reflect.Type;
import java.util.Collection;


@Data
public final class FieldInfo {

    private final Class<?> clazz;

    /**
     * 字段
     */
    private final Field field;

    /**
     * 是否集合字段
     */
    private final boolean collection;

    /**
     * 字段的type
     */
    private final Type fieldType;

    /**
     * 字段的类型
     */
    private final Class<?> typeClass;

    /**
     * 字段的映射类型 假如是List<T>,则是T的具体类型
     */
    private final Class<?> finalClass;

    /**
     * @param clazz 具体类的class，假如是继承，不能父类
     * @param field
     */
    public FieldInfo(Class clazz, Field field) {
        this.clazz = clazz;
        this.field = field;
        this.fieldType = TypeParameterResolver.resolveFieldType(field, clazz);
        this.typeClass = FieldUtil.getFieldType(this.fieldType);
        this.finalClass = FieldUtil.getFieldFinalType(this.fieldType, field);
        this.collection = Collection.class.isAssignableFrom(field.getType());
    }

    public FieldInfo(Class clazz, Field field, Type fieldType, Class<?> typeClass, Class<?> finalClass, boolean collection) {
        this.clazz = clazz;
        this.field = field;
        this.fieldType = fieldType;
        this.typeClass = typeClass;
        this.finalClass = finalClass;
        this.collection = collection;
    }
}
