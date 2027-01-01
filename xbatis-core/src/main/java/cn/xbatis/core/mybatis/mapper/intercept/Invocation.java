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

package cn.xbatis.core.mybatis.mapper.intercept;


import java.lang.reflect.Method;

public interface Invocation {

    /**
     * 执行原生方法
     *
     * @return 返回原方法的执行结果
     * @throws Throwable
     */
    Object proceed() throws Throwable;

    /**
     * 获取目标，一般都Mapper的代理类
     *
     * @return 目标
     */
    Object getTarget();

    /**
     * 获取拦截的方法
     *
     * @return 当前方法
     */
    Method getMethod();

    /**
     * 获取方法的参数
     *
     * @return 当前的参数
     */
    Object[] getArguments();
}
