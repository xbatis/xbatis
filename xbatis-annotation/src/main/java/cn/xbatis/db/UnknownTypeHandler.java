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

package cn.xbatis.db;

import org.apache.ibatis.session.Configuration;
import org.apache.ibatis.type.ObjectTypeHandler;

public class UnknownTypeHandler extends org.apache.ibatis.type.UnknownTypeHandler {

    public static final ObjectTypeHandler OBJECT_TYPE_HANDLER = new ObjectTypeHandler();

    public UnknownTypeHandler(Configuration configuration) {
        super(configuration);
    }

    public static final boolean isUnknownTypeHandler(Class clazz) {
        return org.apache.ibatis.type.UnknownTypeHandler.class.isAssignableFrom(clazz);
    }
}
