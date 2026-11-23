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
package cn.xbatis.core.mybatis.typeHandler;

import org.apache.fory.json.ForyJson;
import org.apache.fory.reflect.TypeRef;

import java.lang.reflect.Type;
import java.util.Objects;

public class ForyJsonTypeHandler extends AbstractJsonTypeHandler {

    private static ForyJson FORY_JSON = ForyJson.builder().build();
    protected TypeRef typeRef;

    public ForyJsonTypeHandler(Type type) {
        super(type);
        typeRef = TypeRef.of(getType());
    }

    public ForyJsonTypeHandler(Class clazz) {
        super(clazz);
        typeRef = TypeRef.of(getType());
    }

    public static ForyJson getForyJson() {
        return FORY_JSON;
    }

    public static void setForyJson(ForyJson foryJson) {
        Objects.requireNonNull(foryJson);
        FORY_JSON = foryJson;
    }

    @Override
    protected String toJson(Object obj) {
        return getForyJson().toJson(obj);
    }

    @Override
    protected Object parseJson(String json) {
        return getForyJson().fromJson(json, typeRef);
    }
}
