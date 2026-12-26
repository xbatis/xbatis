/*
 *  Copyright (c) 2024-2026, Ai东 (abc-127@live.cn) xbatis.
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

package cn.xbatis.core.util;

import cn.xbatis.core.XbatisGlobalConfig;
import cn.xbatis.core.db.reflect.ModelFieldInfo;
import cn.xbatis.core.db.reflect.TableFieldInfo;
import cn.xbatis.db.Model;
import db.sql.api.impl.tookit.Objects;

import java.io.*;
import java.lang.reflect.Type;
import java.util.Collection;
import java.util.Map;

/**
 * 默认值 util
 */
public class DefaultValueUtil {

    public static Object getAndSetDefaultValue(Object entity, TableFieldInfo tableFieldInfo, Map<String, Object> context) {
        Object value = getDefaultValue(tableFieldInfo, tableFieldInfo.getFieldInfo().getFieldType(), context);
        if (Objects.nonNull(value)) {
            //默认值回写
            value = createNewDefaultValue(value);
            TableInfoUtil.setValue(tableFieldInfo, entity, value);
        }
        return value;
    }

    public static Object getAndSetUpdateDefaultValue(Object entity, TableFieldInfo tableFieldInfo, Map<String, Object> context) {
        Object value = getUpdateDefaultValue(tableFieldInfo, tableFieldInfo.getFieldInfo().getFieldType(), context);
        if (Objects.nonNull(value)) {
            //默认值回写
            value = createNewDefaultValue(value);
            TableInfoUtil.setValue(tableFieldInfo, entity, value);
        }
        return value;
    }

    public static <M extends Model<T>, T> Object getAndSetDefaultValue(M model, ModelFieldInfo modelFieldInfo, Map<String, Object> context) {
        Object value = getDefaultValue(modelFieldInfo.getTableFieldInfo(), modelFieldInfo.getFieldInfo().getFieldType(), context);
        if (Objects.nonNull(value)) {
            //默认值回写
            value = createNewDefaultValue(value);
            ModelInfoUtil.setValue(modelFieldInfo, model, value);
        }
        return value;
    }

    public static <M extends Model<T>, T> Object getAndSetUpdateDefaultValue(M model, ModelFieldInfo modelFieldInfo, Map<String, Object> context) {
        Object value = getUpdateDefaultValue(modelFieldInfo.getTableFieldInfo(), modelFieldInfo.getFieldInfo().getFieldType(), context);
        if (Objects.nonNull(value)) {
            //默认值回写
            value = createNewDefaultValue(value);
            ModelInfoUtil.setValue(modelFieldInfo, model, value);
        }
        return value;
    }

    /**
     * 创建新的默认值；注意 基本类型不做处理
     *
     * @param defaultValue
     * @return 新的默认值
     */
    private static Object createNewDefaultValue(Object defaultValue) {
        if (defaultValue == null) {
            return null;
        }
        if (defaultValue instanceof Object[]) {
            return ((Object[]) defaultValue).clone();
        }
        Package pg = defaultValue.getClass().getPackage();
        if (pg != null) {
            String pgName = pg.getName();
            if (pgName.startsWith("java.lang") || pgName.startsWith("java.time")) {
                //基本类型 不用管
                return defaultValue;
            } else if (pgName.startsWith("java.util")) {
                try {
                    if (defaultValue instanceof Collection) {
                        return defaultValue.getClass().getDeclaredConstructor(Collection.class).newInstance(defaultValue);
                    }
                    if (defaultValue instanceof Map) {
                        return defaultValue.getClass().getDeclaredConstructor(Map.class).newInstance(defaultValue);
                    }
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }
        }
        if (!(defaultValue instanceof Serializable)) {
            throw new IllegalArgumentException("默认值必须实现Serializable");
        }
        ObjectOutputStream oos = null;
        ObjectInputStream ois = null;
        try {
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            oos = new ObjectOutputStream(bos);
            oos.writeObject(defaultValue);

            ByteArrayInputStream bis = new ByteArrayInputStream(bos.toByteArray());
            ois = new ObjectInputStream(bis);
            return ois.readObject();
        } catch (Exception e) {
            throw new RuntimeException(e);
        } finally {
            if (oos != null) {
                try {
                    oos.close();
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            }
            if (ois != null) {
                try {
                    ois.close();
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            }
        }
    }

    private static Object getDefaultValue(TableFieldInfo tableFieldInfo, Type defaultValueType, Map<String, Object> context) {
        if (StringPool.EMPTY.equals(tableFieldInfo.getTableFieldAnnotation().defaultValue())) {
            return null;
        }
        return XbatisGlobalConfig.getDefaultValue(tableFieldInfo.getFieldInfo().getClazz(), defaultValueType, tableFieldInfo.getTableFieldAnnotation().defaultValue(), context);
    }

    private static Object getUpdateDefaultValue(TableFieldInfo tableFieldInfo, Type defaultValueType, Map<String, Object> context) {
        if (StringPool.EMPTY.equals(tableFieldInfo.getTableFieldAnnotation().updateDefaultValue())) {
            return null;
        }
        return XbatisGlobalConfig.getDefaultValue(tableFieldInfo.getFieldInfo().getClazz(), defaultValueType, tableFieldInfo.getTableFieldAnnotation().updateDefaultValue(), context);
    }

}
