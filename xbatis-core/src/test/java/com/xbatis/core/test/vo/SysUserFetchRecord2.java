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

package com.xbatis.core.test.vo;

import cn.xbatis.core.db.reflect.Ref;
import cn.xbatis.db.annotations.Fetch;
import cn.xbatis.db.annotations.PutEnumValue;
import cn.xbatis.db.annotations.ResultEntity;
import com.xbatis.core.test.DO.SysRole;
import com.xbatis.core.test.DO.SysUser;
import lombok.Data;

import java.util.List;

@Data
@ResultEntity(SysUser.class)
public class SysUserFetchRecord2 {

    private final Integer id;

    private final String userName;

    private final String password;

    @Fetch(property = "id", targetProperty = "id", target = SysUser.class)
    private final Ref<SysUser> sysUser;

    @PutEnumValue(property = "id", target = PutValueEnum.class)
    private final String id2;

    @Fetch(property = "role_id", targetProperty = "id", target = SysRole.class)
    private Ref<List<SysRole>> sysUser2;

}
