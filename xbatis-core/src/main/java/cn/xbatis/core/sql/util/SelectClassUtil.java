/*
 *  Copyright (c) 2024-2026, Ai东 (abc-127@live.cn) xbatis.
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

package cn.xbatis.core.sql.util;


import cn.xbatis.core.db.reflect.*;
import cn.xbatis.core.sql.MybatisCmdFactory;
import cn.xbatis.core.sql.executor.XbatisTable;
import cn.xbatis.db.annotations.ResultEntity;
import cn.xbatis.db.annotations.Table;
import db.sql.api.Cmd;
import db.sql.api.impl.cmd.executor.AbstractQuery;

import java.util.ArrayList;
import java.util.List;

public final class SelectClassUtil {

    public static void buildSelect(AbstractQuery query, List<ResultFieldInfo> resultFieldInfos, List<Cmd> cmdList, boolean throwExceptionWhenNonEntityRefField) {
        resultFieldInfos.stream().filter(item -> {
                    boolean isEntityRefField = item instanceof ResultTableFieldInfo || item instanceof ResultCalcFieldInfo;
                    if (!isEntityRefField && throwExceptionWhenNonEntityRefField) {
                        throw new RuntimeException("包含非实体类引用字段，无法自动select");
                    }
                    return isEntityRefField;
                })
                .forEach(item -> {
                    if (item instanceof ResultTableFieldInfo) {
                        ResultTableFieldInfo resultTableFieldInfo = (ResultTableFieldInfo) item;
                        if (!resultTableFieldInfo.getTableFieldInfo().isExists()) {
                            return;
                        }
                        Cmd tableField = query.$().field(resultTableFieldInfo.getTableInfo().getType(), resultTableFieldInfo.getTableFieldInfo().getField().getName(), resultTableFieldInfo.getStorey());
                        if (!cmdList.contains(tableField)) {
                            cmdList.add(tableField);
                        }
                    } else if (item instanceof ResultCalcFieldInfo) {
                        ResultCalcFieldInfo resultCalcFieldInfo = (ResultCalcFieldInfo) item;
                        cmdList.add(resultCalcFieldInfo.getCmd(query.$()));
                    } else {
                        throw new RuntimeException("<UNK>select");
                    }
                });
    }

    public static void buildNestedSelect(AbstractQuery query, List<NestedResultInfo> nestedResultInfos, List<Cmd> cmdList, boolean throwExceptionWhenNonEntityRefField) {
        nestedResultInfos.forEach(item -> {
            buildSelect(query, item.getResultFieldInfos(), cmdList, throwExceptionWhenNonEntityRefField);
            buildNestedSelect(query, item.getNestedResultInfos(), cmdList, throwExceptionWhenNonEntityRefField);
        });
    }

    public static List<Cmd> buildSelect(AbstractQuery query, Class clazz, int storey, List<Cmd> cmdList, boolean throwExceptionWhenNonEntityRefField) {
        if (clazz.isAnnotationPresent(ResultEntity.class)) {
            ResultInfo resultInfo = ResultInfos.get(clazz);
            buildSelect(query, resultInfo.getResultFieldInfos(), cmdList, throwExceptionWhenNonEntityRefField);
            buildNestedSelect(query, resultInfo.getNestedResultInfos(), cmdList, throwExceptionWhenNonEntityRefField);
        } else if (clazz.isAnnotationPresent(Table.class)) {
            MybatisCmdFactory cmdFactory = (MybatisCmdFactory) query.$();
            XbatisTable table = cmdFactory.table(clazz, storey);
            for (TableFieldInfo tableFieldInfo : table.getTableInfo().getTableFieldInfos()) {
                if (tableFieldInfo.getTableFieldAnnotation().select() && tableFieldInfo.isExists()) {
                    cmdList.add(cmdFactory.field(table, tableFieldInfo));
                }
            }
        } else if (throwExceptionWhenNonEntityRefField) {
            throw new RuntimeException("包含非实体类引用字段，无法自动select");
        }
        return cmdList;
    }

    public static List<Cmd> select(AbstractQuery query, Class clazz) {
        return select(query, clazz, 1);
    }

    public static List<Cmd> select(AbstractQuery query, Class clazz, int storey) {
        List<Cmd> list = new ArrayList<>();
        query.select(buildSelect(query, clazz, storey, list, false));
        return list;
    }

    public static List<Cmd> select(AbstractQuery query, int storey, Class[] entities) {
        List<Cmd> list = new ArrayList<>();
        for (Class entity : entities) {
            buildSelect(query, entity, storey, list, false);
        }
        query.select(list);
        return list;
    }
}
