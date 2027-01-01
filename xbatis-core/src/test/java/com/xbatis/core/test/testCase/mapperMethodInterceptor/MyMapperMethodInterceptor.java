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

import cn.xbatis.core.mybatis.mapper.intercept.Invocation;
import cn.xbatis.core.mybatis.mapper.intercept.MethodInterceptor;

public class MyMapperMethodInterceptor implements MethodInterceptor {


    @Override
    public Object around(Invocation invocation) throws Throwable {
        try {
            System.out.println("1111->>>>>" + invocation.getMethod());
            if (invocation.getMethod().isAnnotationPresent(MapperLimit.class)) {
                System.out.println(">>1111>>>>>>>start");
            }
            return invocation.proceed();
        } finally {
            System.out.println(">>1111>>>>>>>end");
        }
    }
}
