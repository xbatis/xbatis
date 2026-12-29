package com.xbatis.core.test.vo;

import cn.xbatis.db.annotations.ResultEntity;
import com.xbatis.core.test.DO.SysUser;
import lombok.Data;

@Data
@ResultEntity(SysUser.class)
public class SysUserRecord2 {

    private final Integer id;

    private final String userName;

    private final String password;
}
