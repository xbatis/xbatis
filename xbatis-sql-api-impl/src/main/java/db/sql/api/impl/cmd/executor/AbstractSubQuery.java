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

package db.sql.api.impl.cmd.executor;

import db.sql.api.Cmd;
import db.sql.api.Getter;
import db.sql.api.SqlBuilderContext;
import db.sql.api.cmd.GetterField;
import db.sql.api.cmd.basic.Alias;
import db.sql.api.cmd.basic.IDataset;
import db.sql.api.cmd.basic.IDatasetField;
import db.sql.api.cmd.executor.ISubQuery;
import db.sql.api.impl.cmd.CmdFactory;
import db.sql.api.impl.cmd.basic.DatasetField;
import db.sql.api.impl.cmd.basic.Table;
import db.sql.api.impl.cmd.basic.TableField;
import db.sql.api.impl.cmd.condition.Exists;
import db.sql.api.impl.cmd.condition.In;
import db.sql.api.impl.cmd.condition.NotExists;
import db.sql.api.impl.cmd.condition.NotIn;
import db.sql.api.impl.cmd.struct.*;
import db.sql.api.impl.cmd.struct.query.*;
import db.sql.api.impl.tookit.Objects;
import db.sql.api.impl.tookit.SqlConst;

import java.security.InvalidParameterException;
import java.util.function.Function;

public abstract class AbstractSubQuery<SELF extends AbstractSubQuery<SELF, CMD_FACTORY>, CMD_FACTORY extends CmdFactory>
        extends AbstractQuery<SELF, CMD_FACTORY>

        implements ISubQuery<SELF,
        Table,
        TableField,
        DatasetField,
        Cmd,
        Object,
        CMD_FACTORY,
        ConditionChain,
        With,
        Select,
        From,
        Join,
        On,
        Where,
        GroupBy,
        Having,
        OrderBy,
        Limit,
        ForUpdate,
        ForShare,
        Union
        >,
        db.sql.api.cmd.basic.IDataset<SELF, DatasetField> {

    protected String alias;

    protected AbstractQuery<?, ?> parent;

    public AbstractSubQuery(CMD_FACTORY $) {
        super($);
    }

    public AbstractSubQuery(Where where) {
        super(where);
    }

    public void setParent(AbstractQuery parent) {
        this.parent = parent;
    }

    @Override
    public String getAlias() {
        return alias;
    }

    public SELF as(String alias) {
        this.alias = alias;
        return (SELF) this;
    }

    @Override
    public DatasetField $(String columnName) {
        return new DatasetField(this, columnName);
    }

    @Override
    protected <E, DATASET extends IDataset<DATASET, DATASET_FIELD>, DATASET_FIELD extends IDatasetField<DATASET_FIELD>> DATASET_FIELD $(IDataset<DATASET, DATASET_FIELD> dataset, Getter<E> getter) {
        return super.$(dataset, getter);
    }

    @Override
    protected <DATASET extends IDataset<DATASET, DATASET_FIELD>, DATASET_FIELD extends IDatasetField<DATASET_FIELD>> DATASET_FIELD $(IDataset<DATASET, DATASET_FIELD> dataset, String columnName) {
        return super.$(dataset, columnName);
    }

    /**
     * select 列，并在父级上select；就是同时父查询也select的意思
     *
     * @param clazz 类；实体或VO类
     * @param <T>   实体类型
     * @return
     */
    public <T> SELF selectAndExpose(Class<T> clazz) {
        throw new IllegalArgumentException("Not support");
    }

    /**
     * select 列，并在父级上select；就是同时父查询也select的意思
     *
     * @param clazz  类；实体或VO类
     * @param storey 层级
     * @param <T>    实体类型
     * @return
     */
    public <T> SELF selectAndExpose(Class<T> clazz, int storey) {
        throw new IllegalArgumentException("Not support");
    }

    /**
     * select 列，并在父级上select；就是同时父查询也select的意思
     *
     * @param column 列
     * @param when   是否有效
     * @param <T>    实体类型
     * @return
     */
    public <T> SELF selectAndExpose(boolean when, Getter<T> column) {
        if (!when) {
            return (SELF) this;
        }
        return this.selectAndExpose(column);
    }


    /**
     * select 列，并在父级上select；就是同时父查询也select的意思
     *
     * @param column 列
     * @param when   是否有效
     * @param f      函数;输入是外层列，输出是一个Cmd
     * @param <T>    实体类型
     * @return
     */
    public <T> SELF selectAndExpose(boolean when, Getter<T> column, Function<TableField, Cmd> f) {
        if (!when) {
            return (SELF) this;
        }
        return this.selectAndExpose(column, f);
    }

    /**
     * select 列，并在父级上select；就是同时父查询也select的意思
     *
     * @param column 列
     * @param when   是否有效
     * @param storey 列实体类的层级
     * @param <T>    实体类型
     * @return
     */
    public <T> SELF selectAndExpose(boolean when, Getter<T> column, int storey) {
        if (!when) {
            return (SELF) this;
        }
        return this.selectAndExpose(column, storey);
    }

    /**
     * select 列，并在父级上select；就是同时父查询也select的意思
     *
     * @param column 列
     * @param when   是否有效
     * @param f      函数;输入是外层列，输出是一个Cmd
     * @param storey 列实体类的层级
     * @param <T>    实体类型
     * @return
     */
    public <T> SELF selectAndExpose(boolean when, Getter<T> column, int storey, Function<TableField, Cmd> f) {
        if (!when) {
            return (SELF) this;
        }
        return this.selectAndExpose(column, storey, f);
    }

    /**
     * select 列，并在父级上select
     *
     * @param columns 列
     * @param <T>     实体类型
     * @return
     */
    public <T> SELF selectAndExpose(boolean when, Getter<T>... columns) {
        if (!when) {
            return (SELF) this;
        }
        return this.selectAndExpose(columns);
    }

    /**
     * select 列，并在父级上select
     *
     * @param columns 列
     * @param <T>     实体类型
     * @return
     */
    public <T> SELF selectAndExpose(boolean when, int storey, Getter<T>... columns) {
        if (!when) {
            return (SELF) this;
        }
        return this.selectAndExpose(storey, columns);
    }

    /**
     * select 列，并在父级上select；就是同时父查询也select的意思
     *
     * @param column 列
     * @param f      函数;输入是外层列，输出是一个Cmd
     * @param <T>    实体类型
     * @return
     */
    public <T> SELF selectAndExpose(Getter<T> column, Function<TableField, Cmd> f) {
        return this.selectAndExpose(column, 1, f);
    }

    /**
     * select 列，并在父级上select；就是同时父查询也select的意思
     *
     * @param columns 列
     * @param <T>     实体类型
     * @return
     */
    public <T> SELF selectAndExpose(Getter<T>... columns) {
        return this.selectAndExpose(1, columns);
    }

    /**
     * select 列，并在父级上select
     *
     * @param columns 列
     * @param <T>     实体类型
     * @return
     */
    public <T> SELF selectAndExpose(int storey, Getter<T>... columns) {
        for (Getter<T> column : columns) {
            this.selectAndExpose(column, storey, null);
        }
        return (SELF) this;
    }

    /**
     * select 列，并在父级上select
     *
     * @param columns 列
     * @param f       多列转1列的函数
     * @return
     */
    public <C extends Alias<C> & Cmd> SELF selectAndExpose(GetterField<?>[] columns, Function<TableField[], C> f) {
        if (this.parent == null) {
            throw new InvalidParameterException("parent must be not null");
        }
        Function<TableField[], Cmd> pf = cs -> {
            C newC = f.apply(cs);
            this.parent.select(this.$(this, newC));
            return newC;
        };
        this.select(columns, pf);
        return (SELF) this;
    }

    /**
     * select 列，并在父级上select
     *
     * @param column column 列
     * @param storey 列实体类的层级
     * @param f      函数;输入是外层列，输出是一个Cmd
     * @param <T>    实体类型
     * @return
     */
    public <T> SELF selectAndExpose(Getter<T> column, int storey, Function<TableField, Cmd> f) {
        if (this.parent == null) {
            throw new InvalidParameterException("parent must be not null");
        }
        this.select(column, storey, f);
        this.parent.select(this, column);
        return (SELF) this;
    }

    /**
     * select 列，并在父级上select
     *
     * @param column 列
     * @param <T>    实体类型
     * @return
     */
    public <T> SELF selectAndExpose(Getter<T> column) {
        return this.selectAndExpose(column, 1, null);
    }

    /**
     * select 列，并在父级上select
     *
     * @param column column 列
     * @param storey 列实体类的层级
     * @param <T>    实体类型
     * @return
     */
    public <T> SELF selectAndExpose(Getter<T> column, int storey) {
        return this.selectAndExpose(column, storey, null);
    }

    public DatasetField $outerField(String columnName) {
        return super.$(this, columnName);
    }

    public DatasetField $outerField(IDataset root, AbstractSubQuery subQuery, TableField tableField) {
        Select select = subQuery.getSelect();
        for (Cmd cmd : select.getSelectField()) {
            if (cmd instanceof IDatasetField) {
                IDatasetField df = (IDatasetField) cmd;
                if (df.getName().equals(tableField.getName())) {
                    if (df.getTable() == tableField.getTable()) {
                        //同个对象
                        return new DatasetField(root, df.getAlias() == null || df.getAlias().isEmpty() ? df.getName() : df.getAlias());
                    } else if (df instanceof TableField && ((Table) df.getTable()).isSameTable(tableField.getTable())) {
                        //同个表名 列名
                        return new DatasetField(root, df.getAlias() == null || df.getAlias().isEmpty() ? df.getName() : df.getAlias());
                    }
                }

                //如果是子查询字段，则从深度继续查找
                if (df.getTable() instanceof AbstractSubQuery) {
                    AbstractSubQuery subQuery2 = (AbstractSubQuery) df.getTable();
                    DatasetField datasetField = this.$outerField(root, subQuery2, tableField);
                    if (Objects.nonNull(datasetField)) {
                        return datasetField;
                    }
                }
            }
        }
        return null;
    }

    /**
     * 外部字段
     *
     * @param getter
     * @param <E>
     * @return DatasetField
     */
    public <E> DatasetField $outerField(Getter<E> getter) {
        return this.$outerField(getter, false, true);
    }

    /**
     * 外部字段
     *
     * @param getter
     * @param depth               是否深度引用，非深度引用只是 别名.getter的对应的列名；如果是深度的匹配（只能针对那些没有包装过的字段）
     * @param throwExWhenNotFound 找不到抛异常
     * @param <E>
     * @return DatasetField
     */
    public <E> DatasetField $outerField(Getter<E> getter, boolean depth, boolean throwExWhenNotFound) {
        if (!depth) {
            return super.$(this, getter);
        }
        TableField tableField = this.$(getter);
        DatasetField datasetField = this.$outerField(this, this, tableField);
        if (Objects.nonNull(datasetField)) {
            return datasetField;
        }
        if (!throwExWhenNotFound) {
            return null;
        }
        throw new RuntimeException("cannot find dataset field");
    }

    @Override
    public StringBuilder sql(Cmd module, Cmd parent, SqlBuilderContext context, StringBuilder sqlBuilder) {

        if (parent instanceof In || parent instanceof NotIn || parent instanceof Exists || parent instanceof NotExists || parent instanceof With) {
            return super.sql(module, parent, context, sqlBuilder);
        }
        sqlBuilder.append(SqlConst.BRACKET_LEFT);
        sqlBuilder = super.sql(module, parent, context, sqlBuilder);
        sqlBuilder.append(SqlConst.BRACKET_RIGHT);
        if (this.getAlias() != null) {
            sqlBuilder.append(SqlConst.AS(context.getDbType())).append(this.getAlias());
        } else if (parent instanceof From) {
            sqlBuilder.append(" T ");
        }
        return sqlBuilder;
    }


}

