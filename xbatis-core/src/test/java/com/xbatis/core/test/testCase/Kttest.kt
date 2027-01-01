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

package com.xbatis.core.test.testCase

import cn.xbatis.core.sql.executor.chain.QueryChain
import com.xbatis.core.test.DO.SysRole
import com.xbatis.core.test.mapper.SysRoleMapper
import org.junit.jupiter.api.Test

class Kttest : BaseTest() {

    fun test() {
        val id = SysRole::getId
        val id2 = SysRole::getId
        sqlSessionFactory.openSession(false).use { session ->
            var mapper = session.getMapper(SysRoleMapper::class.java)
            QueryChain.of(mapper)
                .select(SysRole::getCreateTime)
                .select(SysRole::getId, SysRole::getId, id, id, id, id2, id2, SysRole::getName)
                .from(SysRole::class.java)
                .list()
                .forEach { i -> println(i) }
        }
    }

    @Test
    fun testGetter() {
        test()
        test()
    }
}

