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

package cn.xbatis.db.annotations;

import cn.xbatis.db.ColumnNameRule;
import cn.xbatis.db.DatabaseCaseRule;

import java.lang.annotation.*;

@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface Table {

    /**
     * 表名
     *
     * @return 表名
     */
    String value() default "";

    /**
     * 数据库的 schema
     *
     * @return 数据库的 schema
     */
    String schema() default "";

    /**
     * 列名规则
     *
     * @return ColumnNameRule
     * @see ColumnNameRule
     */
    ColumnNameRule columnNameRule() default ColumnNameRule.IGNORE;

    /**
     * 数据库大小写规则
     *
     * @return DatabaseCaseRule
     */
    DatabaseCaseRule databaseCaseRule() default DatabaseCaseRule.DEFAULT;

    /**
     * 是否表；如果是视图，设置为false；
     *
     * @return 是否是表
     */
    boolean table() default true;
}
