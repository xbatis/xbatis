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

package com.xbatis.core.test.DO;

import cn.xbatis.core.mybatis.typeHandler.FastjsonTypeHandler;
import cn.xbatis.core.mybatis.typeHandler.MultiValueTypeHandler;
import cn.xbatis.db.annotations.TableField;
import lombok.Data;
import lombok.experimental.FieldNameConstants;
import org.apache.ibatis.type.JdbcType;

import java.util.List;
import java.util.Map;

@Data
@FieldNameConstants
public class FetchAddrBase<T> {

    @TableField(typeHandler = MultiValueTypeHandler.class, jdbcType = JdbcType.BINARY, defaultValue = "[2,4]")
    private T[] addrs2;

    @TableField(typeHandler = FastjsonTypeHandler.class, jdbcType = JdbcType.BINARY, defaultValue = "[1,2,3]")
    private List<T> addrs3;

    @TableField(value = "map", typeHandler = FastjsonTypeHandler.class, jdbcType = JdbcType.BINARY, defaultValue = "'{\"a\":1,\"b\":2,\"c\":3}'")
    private Map<String, Integer> map;
}
