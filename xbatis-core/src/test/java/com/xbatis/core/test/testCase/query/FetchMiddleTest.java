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

package com.xbatis.core.test.testCase.query;

import cn.xbatis.core.sql.executor.chain.QueryChain;
import com.xbatis.core.test.DO.SysRole;
import com.xbatis.core.test.mapper.SysRoleMapper;
import com.xbatis.core.test.mapper.SysUserMapper;
import com.xbatis.core.test.testCase.BaseTest;
import com.xbatis.core.test.vo.SysUserMiddleFetchVO;
import com.xbatis.core.test.vo.SysUserMiddleMergeFetchVO;
import org.apache.ibatis.session.SqlSession;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class FetchMiddleTest extends BaseTest {

    @Test
    public void fetchMiddleTest() {
        try (SqlSession session = this.sqlSessionFactory.openSession(false)) {
            SysUserMapper sysUserMapper = session.getMapper(SysUserMapper.class);
            SysRoleMapper sysRoleMapper = session.getMapper(SysRoleMapper.class);

            List<SysUserMiddleFetchVO> list = QueryChain.of(sysUserMapper)
                    .returnType(SysUserMiddleFetchVO.class, i -> {
                        System.out.println(i.getSysRoleList().size());
                    })
                    .list();

            System.out.println(list);

            SysRole sysRole1 = sysRoleMapper.getById(1);
            SysRole sysRole2 = sysRoleMapper.getById(2);

            assertEquals(list.get(0).getSysRoleList().size(), 2);
            assertEquals(list.get(0).getSysRoleList().get(0), sysRole1);
            assertEquals(list.get(0).getSysRoleList().get(1), sysRole2);

            assertEquals(list.get(0).getCnts(), 2);

            assertEquals(list.get(1).getSysRoleList().size(), 1);
            assertEquals(list.get(1).getSysRoleList().get(0), sysRole2);

            assertEquals(list.get(1).getCnts(), 1);
        }
    }

    @Test
    public void fetchMiddleMergeTest() {
        try (SqlSession session = this.sqlSessionFactory.openSession(false)) {
            SysUserMapper sysUserMapper = session.getMapper(SysUserMapper.class);
            SysRoleMapper sysRoleMapper = session.getMapper(SysRoleMapper.class);

            List<SysUserMiddleMergeFetchVO> list = QueryChain.of(sysUserMapper)
                    .returnType(SysUserMiddleMergeFetchVO.class, i -> {
                        System.out.println(i.getSysRoleIdList().size());
                    })
                    .list();

            System.out.println(list);

            SysRole sysRole1 = sysRoleMapper.getById(1);
            SysRole sysRole2 = sysRoleMapper.getById(2);

            assertEquals(list.get(0).getSysRoleIdList().size(), 2);
            assertEquals(list.get(0).getSysRoleIdList().get(0), sysRole1.getId());
            assertEquals(list.get(0).getSysRoleIdList().get(1), sysRole2.getId());

            assertEquals(list.get(0).getSysRoleNameList().size(), 2);
            assertEquals(list.get(0).getSysRoleNameList().get(0), sysRole1.getName());
            assertEquals(list.get(0).getSysRoleNameList().get(1), sysRole2.getName());

            assertEquals(list.get(0).getCnts(), 2);

            assertEquals(list.get(1).getSysRoleIdList().size(), 1);
            assertEquals(list.get(1).getSysRoleIdList().get(0), sysRole2.getId());
            assertEquals(list.get(1).getSysRoleNameList().size(), 1);
            assertEquals(list.get(1).getSysRoleNameList().get(0), sysRole2.getName());

            assertEquals(list.get(1).getCnts(), 1);
        }
    }
}
