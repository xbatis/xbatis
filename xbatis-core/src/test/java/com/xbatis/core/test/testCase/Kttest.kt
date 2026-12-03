package com.xbatis.core.test.testCase

import cn.xbatis.core.sql.executor.chain.QueryChain
import com.xbatis.core.test.DO.SysRole
import com.xbatis.core.test.mapper.SysRoleMapper
import org.junit.jupiter.api.Test

class Kttest : BaseTest() {

    @Test
    fun testGetter() {
        sqlSessionFactory.openSession(false).use { session ->
            var mapper = session.getMapper(SysRoleMapper::class.java)
            QueryChain.of(mapper)
                .select(SysRole::getCreateTime)
                .select(SysRole::getId, SysRole::getId,SysRole::getName)
                .from(SysRole::class.java)
                .list()
                .forEach { i -> println(i) };
        }

    }
}

