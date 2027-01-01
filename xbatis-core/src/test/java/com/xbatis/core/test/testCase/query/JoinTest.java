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

import cn.xbatis.core.mybatis.mapper.context.Pager;
import cn.xbatis.core.sql.executor.Query;
import cn.xbatis.core.sql.executor.SubQuery;
import cn.xbatis.core.sql.executor.chain.QueryChain;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.xbatis.core.test.DO.SysRole;
import com.xbatis.core.test.DO.SysUser;
import com.xbatis.core.test.mapper.SysRoleMapper;
import com.xbatis.core.test.mapper.SysUserMapper;
import com.xbatis.core.test.testCase.BaseTest;
import com.xbatis.core.test.testCase.TestDataSource;
import com.xbatis.core.test.vo.NestedTestVO;
import com.xbatis.core.test.vo.SysUserJoinSelfVo;
import db.sql.api.DbType;
import db.sql.api.cmd.GetterFields;
import db.sql.api.cmd.JoinMode;
import db.sql.api.impl.cmd.Methods;
import db.sql.api.impl.cmd.dbFun.FunctionInterface;
import db.sql.api.impl.tookit.SQLPrinter;
import org.apache.ibatis.session.SqlSession;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;


public class JoinTest extends BaseTest {

    @Test
    public void defaultAddOn() {
        try (SqlSession session = this.sqlSessionFactory.openSession(false)) {
            SysUserMapper sysUserMapper = session.getMapper(SysUserMapper.class);

            Integer count = QueryChain.of(sysUserMapper)
                    .select(SysUser::getId, c -> c.count())
                    .from(SysUser.class)
                    .join(SysUser::getRole_id, SysRole::getId)
                    .join(SysUser::getRole_id, SysRole::getId, on -> on.gt(SysRole::getId, 0))
                    .join(SysRole::getId, SysUser::getRole_id, on -> on.where(Methods.TRUE()))
                    .returnType(Integer.class)
                    .get();


            assertEquals(Integer.valueOf(2), count, "defaultAddOn");

            count = QueryChain.of(sysUserMapper)
                    .select(SysUser::getId, c -> c.count())
                    .from(SysRole.class)
                    .join(SysRole.class, SysUser.class)
                    .returnType(Integer.class)
                    .get();


            assertEquals(Integer.valueOf(2), count, "defaultAddOn");
        }
    }

    @Test
    public void customAddOn() {
        try (SqlSession session = this.sqlSessionFactory.openSession(false)) {
            SysUserMapper sysUserMapper = session.getMapper(SysUserMapper.class);
            Integer count = QueryChain.of(sysUserMapper)
                    .select(SysUser::getId, FunctionInterface::count)
                    .from(SysUser.class)
                    .join(SysUser.class, SysRole.class, on -> on.eq(SysUser::getRole_id, SysRole::getId).like(SysUser::getUserName, "test1"))
                    .returnType(Integer.class)
                    .get();


            assertEquals(Integer.valueOf(1), count, "customAddOn");
        }
    }

    @Test
    public void innerJoin() {
        try (SqlSession session = this.sqlSessionFactory.openSession(false)) {
            SysUserMapper sysUserMapper = session.getMapper(SysUserMapper.class);
            Integer count = QueryChain.of(sysUserMapper)
                    .select(SysUser::getId, FunctionInterface::count)
                    .from(SysUser.class)
                    .join(SysUser.class, SysRole.class)
                    .returnType(Integer.class)
                    .get();
            assertEquals(Integer.valueOf(2), count, "innerJoin");
        }

        try (SqlSession session = this.sqlSessionFactory.openSession(false)) {
            SysUserMapper sysUserMapper = session.getMapper(SysUserMapper.class);
            Map<String, Object> map = QueryChain.of(sysUserMapper)
                    .select(SysUser.class)
                    .from(SysUser.class)
                    .returnType(Map.class)
                    .orderBy(SysUser::getId)
                    .limit(1)
                    .get();
            assertNotNull(map);
            assertTrue(map instanceof Map);
        }

        try (SqlSession session = this.sqlSessionFactory.openSession(false)) {
            SysUserMapper sysUserMapper = session.getMapper(SysUserMapper.class);
            List<Map<String, Object>> maps = QueryChain.of(sysUserMapper)
                    .select(SysUser.class)
                    .from(SysUser.class)
                    .returnMap()
                    .list();
            System.out.println(maps.get(0).getClass());
            assertEquals(HashMap.class, maps.get(0).getClass());
            assertEquals(3, maps.size());
        }
    }

    @Test
    public void leftJoin() {
        try (SqlSession session = this.sqlSessionFactory.openSession(false)) {
            SysUserMapper mapper = session.getMapper(SysUserMapper.class);
            Pager pager = QueryChain.of(mapper)
                    .from(SysUser.class)
                    .join(JoinMode.LEFT, SysUser.class, SysRole.class)
                    .paging(Pager.of(10));
            assertEquals(Integer.valueOf(3), pager.getTotal(), "leftJoin");
        }
    }

    @Test
    public void rightJoin() {
        if (TestDataSource.DB_TYPE == DbType.SQLITE) {
            //SQLITE 不支持RIGHT JOIN
            return;
        }

        try (SqlSession session = this.sqlSessionFactory.openSession(false)) {
            SysUserMapper sysUserMapper = session.getMapper(SysUserMapper.class);
            Integer count = QueryChain.of(sysUserMapper)
                    .select(SysUser::getId, c -> c.count())
                    .from(SysUser.class)
                    .join(JoinMode.RIGHT, SysUser.class, SysRole.class)
                    .returnType(Integer.class)
                    .get();
            assertEquals(Integer.valueOf(2), count, "rightJoin");
        }
    }

    @Test
    public void fullJoin() {

        Query query = Query.create()
                .select(SysUser::getId, FunctionInterface::count)
                .from(SysUser.class)
                .join(JoinMode.FULL, SysUser.class, SysRole.class);

        query.setReturnType(Integer.class);
        check("fullJoin", "SELECT  COUNT( t.id) FROM t_sys_user t  FULL OUTER JOIN t_sys_role t2 ON  t2.id =  t.role_id", query);

    }

    @Test
    public void joinSelf() {
        try (SqlSession session = this.sqlSessionFactory.openSession(false)) {
            SysUserMapper sysUserMapper = session.getMapper(SysUserMapper.class);
            Integer count = QueryChain.of(sysUserMapper)
                    .select(SysUser::getId, FunctionInterface::count)
                    .from(SysUser.class)
                    .join(JoinMode.INNER, SysUser.class, 1, SysUser.class, 2, on -> on.eq(SysUser::getId, 1, SysUser::getRole_id, 2))
                    .returnType(Integer.class)
                    .get();
            assertEquals(Integer.valueOf(2), count, "joinSelf");


            List<SysUserJoinSelfVo> list = QueryChain.of(sysUserMapper)
                    .from(SysUser.class)
                    .leftJoin(SysUser::getRole_id, SysRole::getId, on -> on.or().eq(SysRole::getId, 1))
                    .leftJoin(SysUser.class, 1, SysRole.class, 2, on -> on.eq(SysRole::getId, 2, 2))
                    .orderBy(SysUser::getId)
                    .returnType(SysUserJoinSelfVo.class)
                    .list();
            System.out.println(list);

            assertEquals(list.get(0).getName(), "测试");
            assertEquals(list.get(0).getName2(), "运维");

            assertEquals(list.get(1).getName(), "测试");
            assertEquals(list.get(1).getName2(), "运维");

            assertEquals(list.get(2).getName(), "测试");
            assertEquals(list.get(2).getName2(), "运维");


            list = QueryChain.of(sysUserMapper)
                    .from(SysUser.class)
                    .leftJoin(SysUser::getRole_id, SysRole::getId)
                    .leftJoin(SysUser.class, 1, SysRole.class, 2, on -> on.eq(SysRole::getId, 2, 2))
                    .orderBy(SysUser::getId)
                    .returnType(SysUserJoinSelfVo.class)
                    .list();
            System.out.println(list);

            assertEquals(list.get(0).getName(), null);
            assertEquals(list.get(0).getName2(), "运维");

            assertEquals(list.get(1).getName(), "测试");
            assertEquals(list.get(1).getName2(), "运维");

            assertEquals(list.get(2).getName(), "测试");
            assertEquals(list.get(2).getName2(), "运维");
        }
    }

    @Test
    public void joinSubQuery() {
        try (SqlSession session = this.sqlSessionFactory.openSession(false)) {
            SysUserMapper sysUserMapper = session.getMapper(SysUserMapper.class);

            SubQuery subQuery = SubQuery.create("sub")
                    .select(SysRole.class)
                    .from(SysRole.class)
                    .eq(SysRole::getId, 1);

            List<SysUser> list = QueryChain.of(sysUserMapper)
                    .select(subQuery, SysRole::getId, c -> c.as("xx"))
                    .select(subQuery, "id")
                    .select(SysUser.class)
                    .from(SysUser.class)
                    .join(JoinMode.INNER, SysUser.class, subQuery, on -> on.eq(SysUser::getRole_id, subQuery.$outerField(SysRole::getId)))
                    .eq(subQuery.$outerField(SysRole::getId), 1)
                    .orderBy(subQuery, SysRole::getId)
                    .list();
            assertEquals(2, list.size(), "joinSelf");
        }
    }

    @Test
    public void joinSubQuery2() {
        try (SqlSession session = this.sqlSessionFactory.openSession(false)) {
            SysUserMapper sysUserMapper = session.getMapper(SysUserMapper.class);

            SubQuery subQuery = SubQuery.create("sub")
                    .select(SysRole.class)
                    .from(SysRole.class)
                    .eq(SysRole::getId, 1);

            List<SysUser> list = QueryChain.of(sysUserMapper)
                    .from(subQuery)
                    .join(JoinMode.INNER, subQuery, SysUser.class, on -> on.eq(SysUser::getRole_id, subQuery.$outerField(SysRole::getId)))
                    .eq(subQuery.$outerField(SysRole::getId), 1)
                    .orderBy(subQuery, SysRole::getId)
                    .list();
            assertEquals(2, list.size(), "from subquery and join entity");
        }
    }

    @Test
    public void joinSubQuery3() {
        try (SqlSession session = this.sqlSessionFactory.openSession(false)) {
            SysUserMapper sysUserMapper = session.getMapper(SysUserMapper.class);
            List<SysUser> list = QueryChain.of(sysUserMapper)
                    .from(SysUser.class)
                    .innerJoin(SysUser::getRole_id, SysRole::getId)
                    .innerJoin(SysUser::getRole_id, SysRole::getId, (query, subQuery) -> {
                        subQuery.select(SysRole::getName);
                        query.select(subQuery, SysRole::getName);
                        query.orderBy(subQuery, SysRole::getId);
                    })
                    .innerJoin(SysUser::getRole_id, SysRole::getId, (query, subQuery, on) -> {
                        subQuery.select(SysRole::getId, SysRole::getName);
                        query.select(subQuery, SysRole::getName);
                        query.orderBy(subQuery, SysRole::getId);
                    })
                    .eq(SysUser::getRole_id, 1)

                    .list();
            assertEquals(2, list.size(), "from entity and join subquery");
        }
    }

    @Test
    public void joinSubQuery33() {
        try (SqlSession session = this.sqlSessionFactory.openSession(false)) {
            SysUserMapper sysUserMapper = session.getMapper(SysUserMapper.class);
            List<SysUser> list = QueryChain.of(sysUserMapper)
                    .from(SysUser.class)
                    .innerJoin(SysUser::getRole_id, SysRole::getId)
                    .innerJoin(SysUser::getRole_id, SysRole::getId, (query, subQuery) -> {
                        subQuery.selectAndExpose(SysRole::getName, c -> c.as(SysUser::getUserName));
                    })
                    .innerJoin(SysUser::getRole_id, SysRole::getId, (query, subQuery, on) -> {
                        subQuery.selectAndExpose(GetterFields.of(SysRole::getId, SysRole::getName), cs -> {
                            return Methods.tpl("{0}", cs).as(SysUser::getRole_id);
                        });
                    })
                    .eq(SysUser::getRole_id, 1)
                    .list();
            assertEquals(2, list.size(), "from entity and join subquery");
            assertEquals(1, list.get(0).getRole_id(), "from entity and join subquery");
            assertEquals(1, list.get(1).getRole_id(), "from entity and join subquery");
            assertEquals("测试", list.get(1).getUserName(), "from entity and join subquery");
            assertEquals("测试", list.get(1).getUserName(), "from entity and join subquery");
            assertNull(list.get(0).getId(), "from entity and join subquery");
            assertNull(list.get(1).getId(), "from entity and join subquery");
        }
    }

    @Test
    public void joinSubQuery44() {
        try (SqlSession session = this.sqlSessionFactory.openSession(false)) {
            SysUserMapper sysUserMapper = session.getMapper(SysUserMapper.class);
            List<SysRole> list = QueryChain.of(sysUserMapper)
                    .from(SysUser.class)
                    .innerJoin(SysUser::getRole_id, SysRole::getId)
                    .innerJoin(SysUser::getRole_id, SysRole::getId, (query, subQuery) -> {
                        subQuery.selectAndExpose(SysRole.class);
                    })
                    .eq(SysUser::getRole_id, 1)
                    .returnType(SysRole.class)
                    .list();
            assertEquals(2, list.size(), "from entity and join subquery");
            assertEquals(list.get(0).getId(), 1, "from entity and join subquery");
            assertEquals(list.get(1).getId(), 1, "from entity and join subquery");
        }
    }


    @Test
    public void joinSelf2() {
        try (SqlSession session = this.sqlSessionFactory.openSession(false)) {
            SysUserMapper sysUserMapper = session.getMapper(SysUserMapper.class);

            QueryChain queryChain = QueryChain.of(sysUserMapper)
                    .select(SysUser.class, 2)
                    .leftJoin(SysUser::getId, 1, SysUser::getRole_id, 2)
                    .eq(SysUser::getId, 1);

            List<SysUser> list = queryChain.list();
            System.out.println(list);

            check("joinSelf2 sql", SQLPrinter.sql(queryChain).toLowerCase(Locale.ENGLISH).trim(), "SELECT t2.id , t2.password , t2.role_id , t2.create_time , t2.user_name FROM t_sys_user t LEFT JOIN t_sys_user t2 ON t.id = t2.role_id WHERE t.id =1".toLowerCase());
        }
    }

    @Test
    public void crossJoinTest() {
        try (SqlSession session = this.sqlSessionFactory.openSession(false)) {
            SysRoleMapper sysRoleMapper = session.getMapper(SysRoleMapper.class);
//            List<NestedTestVO>  list= sysRoleMapper.nestedTest();
//            System.out.println(list);
//
//            List<NestedTestVO>  list2= sysRoleMapper.nestedTest2();
//            System.out.println(list2);


            Pager<NestedTestVO> pager = QueryChain.of(sysRoleMapper)
                    .crossJoin(SysUser.class)
                    .returnType(NestedTestVO.class)
                    .paging(Pager.of(10000));

            System.out.println(JSON.toJSONString(pager, SerializerFeature.PrettyFormat));
            assertEquals(6, pager.getTotal());
            assertEquals(2, pager.getResults().size());
            assertEquals(3, pager.getResults().get(0).getRoles().size());
            assertEquals(3, pager.getResults().get(1).getRoles().size());
        }
    }
}
