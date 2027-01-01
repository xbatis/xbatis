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

package com.xbatis.core.test.typeHandler;

import com.xbatis.core.test.vo.SysUserHandlerVo;
import org.apache.ibatis.type.BaseTypeHandler;
import org.apache.ibatis.type.JdbcType;

import java.sql.CallableStatement;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;


public class SysUserTypeHandler extends BaseTypeHandler<SysUserHandlerVo> {
    @Override
    public void setNonNullParameter(PreparedStatement ps, int i, SysUserHandlerVo parameter, JdbcType jdbcType) throws SQLException {

    }

    @Override
    public SysUserHandlerVo getNullableResult(ResultSet rs, String columnName) throws SQLException {
        SysUserHandlerVo vo = new SysUserHandlerVo();
        vo.setId(rs.getInt("id"));
        return vo;
    }

    @Override
    public SysUserHandlerVo getNullableResult(ResultSet rs, int columnIndex) throws SQLException {
        return null;
    }

    @Override
    public SysUserHandlerVo getNullableResult(CallableStatement cs, int columnIndex) throws SQLException {
        return null;
    }
}
