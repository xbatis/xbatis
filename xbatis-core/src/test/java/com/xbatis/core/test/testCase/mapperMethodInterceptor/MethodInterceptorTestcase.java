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

package com.xbatis.core.test.testCase.mapperMethodInterceptor;

import cn.xbatis.core.XbatisGlobalConfig;
import com.xbatis.core.test.mapper.SysUserMapper;
import com.xbatis.core.test.testCase.BaseTest;
import org.apache.ibatis.session.SqlSession;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class MethodInterceptorTestcase extends BaseTest {

    @Test
    public void test() {
        XbatisGlobalConfig.enableInterceptOfficialMapperMethod();
        try (SqlSession session = this.sqlSessionFactory.openSession(false)) {
            SysUserMapper sysUserMapper = session.getMapper(SysUserMapper.class);

            XbatisGlobalConfig.addMapperMethodInterceptor(new MyMapperMethodInterceptor());
            XbatisGlobalConfig.addMapperMethodInterceptor(new MyMapperMethodInterceptor2());
            Integer cnt;
            cnt = sysUserMapper.nativeCount();
            assertEquals(cnt, 3);
//
            cnt = sysUserMapper.javaCount();
            assertEquals(cnt, 3);

            cnt = sysUserMapper.javaLimitAnnotationCount();
            assertEquals(123, cnt);

//            sysUserMapper.getById(1);
        }
    }

    @Test
    public void test2() {
        try (SqlSession session = this.sqlSessionFactory.openSession(false)) {
            SysUserMapper sysUserMapper = session.getMapper(SysUserMapper.class);

            XbatisGlobalConfig.removeMapperMethodInterceptor(MyMapperMethodInterceptor2.class);
            XbatisGlobalConfig.addMapperMethodInterceptor(new MyMapperMethodInterceptor());

            Integer cnt;

            cnt = sysUserMapper.javaLimitAnnotationCount();
            assertEquals(3, cnt);
        }
    }

    @Test
    public void test3() {
        try (SqlSession session = this.sqlSessionFactory.openSession(false)) {
            SysUserMapper sysUserMapper = session.getMapper(SysUserMapper.class);
            XbatisGlobalConfig.removeMapperMethodInterceptor(MyMapperMethodInterceptor.class);
            XbatisGlobalConfig.addMapperMethodInterceptor(new MyMapperMethodInterceptor2());

            Integer cnt;

            cnt = sysUserMapper.javaLimitAnnotationCount();
            assertEquals(123, cnt);
        }
    }
}


