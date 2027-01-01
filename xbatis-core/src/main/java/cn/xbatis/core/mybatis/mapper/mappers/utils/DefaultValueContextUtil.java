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

package cn.xbatis.core.mybatis.mapper.mappers.utils;


import java.util.Iterator;
import java.util.Map;

public class DefaultValueContextUtil {

    /**
     * 移除非同级的数据
     */
    public static void removeNonSameLevelData(Map<String, Object> defaultValueContext) {
        if (defaultValueContext == null || defaultValueContext.isEmpty()) {
            return;
        }

        Iterator<Map.Entry<String, Object>> it = defaultValueContext.entrySet().iterator();
        while (it.hasNext()) {
            //移除非同级的缓存 例如当前时间
            String key = it.next().getKey();
            if (key.contains("{NOW}") || key.contains("{TODAY}")) {
                it.remove();
            }
        }
    }

}
