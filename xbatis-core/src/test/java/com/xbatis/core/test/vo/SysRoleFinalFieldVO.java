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
