package com.xbatis.core.test.vo;

import cn.xbatis.db.annotations.Fetch;
import cn.xbatis.db.annotations.PutEnumValue;
import cn.xbatis.db.annotations.ResultEntity;
import com.xbatis.core.test.DO.SysUser;
import lombok.Data;

@Data
@ResultEntity(SysUser.class)
public class SysUserFetchRecord2 {

    private final Integer id;

    private final String userName;

    private final String password;

    @Fetch(property = "id", targetProperty = "id", target = SysUser.class)
    private final SysUser sysUser;

    @PutEnumValue(property = "id", target = PutValueEnum.class)
    private final String id2;
}
