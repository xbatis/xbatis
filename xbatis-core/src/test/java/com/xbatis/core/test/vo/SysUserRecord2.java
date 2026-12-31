package com.xbatis.core.test.vo;

import cn.xbatis.db.annotations.ResultEntity;
import cn.xbatis.db.annotations.ResultField;
import com.xbatis.core.test.DO.SysUser;
import lombok.Data;

@Data
@ResultEntity(SysUser.class)
public class SysUserRecord2 {

    private final Integer id;

    private final String userName;

    @ResultField({"xx1", "xx2"})
    private final String password;
}
