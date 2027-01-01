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

package cn.xbatis.core.sql;

import db.sql.api.impl.cmd.struct.ConditionChain;

public interface ObjectConditionLifeCycle {

    /**
     * 条件构建前执行
     */
    default void beforeBuildCondition() {
    }

    /**
     * 条件构建后执行
     *
     * @param conditionChain 条件链路器
     */
    default void afterBuildCondition(ConditionChain conditionChain) {
    }
}
