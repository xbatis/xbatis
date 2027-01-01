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

package com.xbatis.core.test.enums;

import cn.xbatis.core.mybatis.typeHandler.EnumSupport;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum BuiltinRole implements EnumSupport<Integer> {
    ADMIN(1), MERCHANT(2);

    private final Integer code;

    public static BuiltinRole of(Integer code) {
        for (BuiltinRole value : values()) if (value.code.equals(code)) return value;
        return null;
    }

    @Override
    public Integer getCode() {
        return code;
    }
}
