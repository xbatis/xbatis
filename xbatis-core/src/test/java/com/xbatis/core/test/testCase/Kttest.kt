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

