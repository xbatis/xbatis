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

import cn.xbatis.core.db.reflect.ResultInfo;
import cn.xbatis.core.db.reflect.ResultInfos;
import cn.xbatis.db.annotations.Fetch;
import cn.xbatis.db.annotations.ResultEntity;
import cn.xbatis.db.annotations.ResultEntityField;
import com.xbatis.core.test.DO.SysRole;
import com.xbatis.core.test.DO.SysUser;
import lombok.Data;

import java.util.List;

@Data
@ResultEntity(SysRole.class)
public class SysRoleFinalFieldVO {

    @ResultEntityField(property = SysRole.Fields.id)
    private final Integer a;

    @ResultEntityField(property = SysRole.Fields.name)
    private final String b;

    @Fetch(property = SysRole.Fields.id, target = SysUser.class, targetProperty = SysUser.Fields.role_id)
    private List<SysUser> users;

    public static void main(String[] args) {
        ResultInfo resultInfo = ResultInfos.get(SysRoleFinalFieldVO.class);
        System.out.println(resultInfo);
    }

}
