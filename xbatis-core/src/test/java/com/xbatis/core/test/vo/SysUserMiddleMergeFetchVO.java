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


import cn.xbatis.db.annotations.Fetch;
import cn.xbatis.db.annotations.ResultEntity;
import com.xbatis.core.test.DO.SysRole;
import com.xbatis.core.test.DO.SysUser;
import com.xbatis.core.test.DO.SysUserRoleMiddle;
import lombok.Data;

import java.util.List;

@Data
@ResultEntity(SysUser.class)
public class SysUserMiddleMergeFetchVO {

    private Integer id;

    @Fetch(property = "id", middle = SysUserRoleMiddle.class
            , middleSourceProperty = SysUserRoleMiddle.Fields.userId
            , middleTargetProperty = SysUserRoleMiddle.Fields.roleId
            , target = SysRole.class, targetProperty = SysRole.Fields.id
            , targetSelectProperty = SysRole.Fields.id
            , orderBy = "[{" + SysRole.Fields.id + "} asc]",
            mergeGroup = "role"
    )
    private List<Integer> sysRoleIdList;


    @Fetch(property = "id", middle = SysUserRoleMiddle.class
            , middleSourceProperty = SysUserRoleMiddle.Fields.userId
            , middleTargetProperty = SysUserRoleMiddle.Fields.roleId
            , target = SysRole.class, targetProperty = SysRole.Fields.id
            , targetSelectProperty = SysRole.Fields.name
            , orderBy = "[{" + SysRole.Fields.id + "} asc]",
            mergeGroup = "role"
    )
    private List<String> sysRoleNameList;


    @Fetch(property = "id", middle = SysUserRoleMiddle.class
            , middleSourceProperty = SysUserRoleMiddle.Fields.userId
            , middleTargetProperty = SysUserRoleMiddle.Fields.roleId
            , target = SysRole.class, targetProperty = SysRole.Fields.id
            , targetSelectProperty = "[count(1)]"
    )
    private Integer cnts;
}
