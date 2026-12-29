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
