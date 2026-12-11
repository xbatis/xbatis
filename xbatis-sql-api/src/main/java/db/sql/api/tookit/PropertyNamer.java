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

package db.sql.api.tookit;

import java.util.Locale;

public class PropertyNamer {
    public final static String GETTER_START = "get";
    public final static String SETTER_START = "set";
    public final static String GETTER_BOOLEAN_START = "is";

    private PropertyNamer() {
    }

    public static String methodToProperty(String methodName) {
        if (methodName.startsWith(GETTER_START)) {
            return getPropertyFormMethod(methodName, 3);
        } else if (methodName.startsWith(GETTER_BOOLEAN_START)) {
            return getPropertyFormMethod(methodName, 2);
        } else if (methodName.startsWith(SETTER_START)) {
            return getPropertyFormMethod(methodName, 3);
        } else {
            return methodName;
        }
    }

    public static String getPropertyFormMethod(String methodName, int startIndex) {
        if (startIndex > 0) {
            methodName = methodName.substring(startIndex);
            if (methodName.length() >= 1) {
                methodName = methodName.substring(0, 1).toLowerCase(Locale.ENGLISH) + methodName.substring(1);
            }
        }
        return methodName;
    }

    public static boolean isProperty(String name) {
        return isGetter(name) || isSetter(name);
    }

    public static boolean isGetter(String name) {
        return name.startsWith("get") && name.length() > 3 || name.startsWith("is") && name.length() > 2;
    }

    public static boolean isSetter(String name) {
        return name.startsWith("set") && name.length() > 3;
    }


    /**
     * 将驼峰命名转换为下划线命名
     *
     * @param str 驼峰命名的字符串
     * @return 转换后的下划线命名的字符串
     */
    public static String camelToUnderscore(String str) {
        if (str == null || str.isEmpty()) {
            return str;
        }

        StringBuilder result = new StringBuilder(str.length() * 2);
        int i = 0;
        char[] chars = str.toCharArray();
        for (char c : chars) {
            if (i > 0 && Character.isUpperCase(c)) {
                result.append('_');
            }
            result.append(Character.toLowerCase(c));
            i++;
        }

        return result.toString();
    }

    /**
     * 首字母小写
     *
     * @return 首字母小写后的名称
     */
    public static String firstToLower(String name) {
        if (name == null || name.isEmpty()) {
            return name;
        }

        char first = name.charAt(0);
        if (Character.isLowerCase(first)) {
            return name;
        }

        char[] chars = name.toCharArray();
        chars[0] = Character.toLowerCase(first);
        return new String(chars);
    }

    /**
     * 首字母大写
     *
     * @return 首字母大写后的名称
     */
    public static String firstToUpperCase(String name) {
        if (name == null || name.isEmpty()) {
            return name;
        }

        char first = name.charAt(0);
        if (Character.isUpperCase(first)) {
            return name;
        }

        char[] chars = name.toCharArray();
        chars[0] = Character.toUpperCase(first);
        return new String(chars);
    }


}
