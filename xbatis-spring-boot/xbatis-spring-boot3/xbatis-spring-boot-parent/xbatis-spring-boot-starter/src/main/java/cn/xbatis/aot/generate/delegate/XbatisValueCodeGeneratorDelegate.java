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

package cn.xbatis.aot.generate.delegate;

import cn.xbatis.ddl.auto.Mode;
import org.mybatis.spring.boot.autoconfigure.XbatisDDLAutoItem;
import org.springframework.aot.generate.ValueCodeGenerator;
import org.springframework.javapoet.CodeBlock;

import java.util.Arrays;
import java.util.stream.Collectors;

public class XbatisValueCodeGeneratorDelegate implements org.springframework.aot.generate.ValueCodeGenerator.Delegate {
    @Override
    public CodeBlock generateCode(ValueCodeGenerator valueCodeGenerator, Object value) {
        if (value instanceof XbatisDDLAutoItem) {
            XbatisDDLAutoItem item = (XbatisDDLAutoItem) value;
            String entitiesCode = Arrays.stream(item.getEntities())
                    .map(clazz -> clazz.getName() + ".class")
                    .collect(Collectors.joining(", "));

            return CodeBlock.of(
                    "new $T($S, $T.$L, new $T[]{$L}, $S)",
                    XbatisDDLAutoItem.class,
                    item.getDbType(),
                    Mode.class, item.getMode().name(),
                    Class.class, entitiesCode,
                    item.getDataSource()
            );
        }
        return null;
    }
}
