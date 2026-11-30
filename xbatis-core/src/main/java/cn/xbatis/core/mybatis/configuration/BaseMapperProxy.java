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

package cn.xbatis.core.mybatis.configuration;

import cn.xbatis.core.XbatisGlobalConfig;
import cn.xbatis.core.dbType.DbTypeUtil;
import cn.xbatis.core.mybatis.mapper.BasicMapper;
import cn.xbatis.core.mybatis.mapper.MybatisMapper;
import cn.xbatis.core.mybatis.mapper.ShareVariableName;
import cn.xbatis.core.mybatis.mapper.context.MapKeySQLCmdQueryContext;
import cn.xbatis.core.mybatis.mapper.context.SQLCmdContext;
import cn.xbatis.core.mybatis.mapper.intercept.MethodInterceptor;
import cn.xbatis.core.mybatis.mapper.intercept.MethodInvocation;
import cn.xbatis.core.mybatis.mapper.mappers.BaseMapper;
import cn.xbatis.core.mybatis.provider.MybatisSQLProvider;
import cn.xbatis.core.mybatis.provider.PreparedSQLProvider;
import cn.xbatis.db.annotations.Paging;
import cn.xbatis.page.IPager;
import cn.xbatis.page.PagerField;
import db.sql.api.function.ThreeFunction;
import db.sql.api.impl.cmd.executor.DbSelectorCall;
import org.apache.ibatis.annotations.SelectProvider;
import org.apache.ibatis.binding.MapperProxy;
import org.apache.ibatis.reflection.ParamNameResolver;
import org.apache.ibatis.session.Configuration;
import org.apache.ibatis.session.SqlSession;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.*;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Function;

public class BaseMapperProxy<T> extends MapperProxy<T> {

    public final static String EXECUTE_METHOD_NAME = "$execute";

    public final static String MAP_WITH_KEY_METHOD_NAME = "$mapWithKey";

    public final static String DB_ADAPT_METHOD_NAME = "dbAdapt";

    public final static String CURRENT_DB_TYPE_METHOD_NAME = "getCurrentDbType";

    public final static String WITH_SQL_SESSION_METHOD_NAME = "withSqlSession";
    private static final int PARAM_NAME_RESOLVER_CONSTRUCTOR_PARAM_CNT;
    private static final Constructor<?> PARAM_NAME_RESOLVER_CONSTRUCTOR;

    static {
        int paramCnt;
        Constructor<?> constructor;
        try {
            constructor = ParamNameResolver.class.getDeclaredConstructor(Configuration.class, Method.class);
            paramCnt = 2;
        } catch (NoSuchMethodException e) {
            try {
                constructor = ParamNameResolver.class.getDeclaredConstructor(Configuration.class, Method.class, Class.class);
                paramCnt = 3;
            } catch (NoSuchMethodException ex) {
                throw new RuntimeException(ex);
            }
        }
        PARAM_NAME_RESOLVER_CONSTRUCTOR = constructor;
        PARAM_NAME_RESOLVER_CONSTRUCTOR_PARAM_CNT = paramCnt;
    }

    protected final SqlSession sqlSession;
    protected final Class<T> mapperInterface;
    private final List<MethodInterceptor> interceptors = XbatisGlobalConfig.getMapperMethodInterceptors();
    protected Map<ShareVariableName, Object> shareVariables = new HashMap<>();


    public BaseMapperProxy(SqlSession sqlSession, Class<T> mapperInterface, Map methodCache) {
        super(sqlSession, mapperInterface, methodCache);
        this.sqlSession = sqlSession;
        this.mapperInterface = mapperInterface;
    }

    protected BasicMapper getBasicMapperFromProxy(Object proxy) {
        if (proxy instanceof BasicMapper) {
            return (BasicMapper) proxy;
        } else if (proxy instanceof MybatisMapper) {
            return ((MybatisMapper) proxy).getBasicMapper();
        }
        return null;
    }

    @Override
    public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
        boolean isSetSQLCmdContext = false;
        boolean isSetMethodIntercepted = false;
        try {
            if (args != null && args.length > 0 && args[0] instanceof SQLCmdContext) {
                SQLCmdContext sqlCmdContext = (SQLCmdContext) args[0];
                if (sqlCmdContext.$getBasicMapper() == null) {
                    isSetSQLCmdContext = true;
                    sqlCmdContext.$setBasicMapper(getBasicMapperFromProxy(proxy));
                }
            }
            //没有拦截器
            if (interceptors == null || interceptors.isEmpty()) {
                return this.doInvoke(proxy, method, args);
            }
            //已经拦截过了 不拦截；只拦截第一个
            Boolean methodIntercepted = (Boolean) shareVariables.get(ShareVariableName.MAPPER_METHOD_INTERCEPTED);
            if (methodIntercepted != null && methodIntercepted) {
                return this.doInvoke(proxy, method, args);
            }

            isSetMethodIntercepted = true;
            shareVariables.put(ShareVariableName.MAPPER_METHOD_INTERCEPTED, true);
            Package pg = method.getDeclaringClass().getPackage();
            if (pg != null) {
                String packageName = pg.getName();
                if (packageName.startsWith("java.")) {
                    //java 自带方法
                    return this.doInvoke(proxy, method, args);
                }
                if (packageName.startsWith(BaseMapper.class.getPackage().getName()) && !XbatisGlobalConfig.isEnableInterceptOfficialMapperMethod()) {
                    //xbatis mapper官方方法且未开启官方方法拦截开关
                    return this.doInvoke(proxy, method, args);
                }
            }

            MethodInvocation methodInvocation = new MethodInvocation(interceptors, proxy, method, args, () -> {
                return doInvoke(proxy, method, args);
            });

            return interceptors.get(0).around(methodInvocation);
        } finally {
            if (isSetMethodIntercepted) {
                shareVariables.remove(ShareVariableName.MAPPER_METHOD_INTERCEPTED);
            }
            if (isSetSQLCmdContext) {
                SQLCmdContext sqlCmdContext = (SQLCmdContext) args[0];
                sqlCmdContext.$setBasicMapper(null);
            }
        }

    }


    public Object doInvoke(Object proxy, Method method, Object[] args) throws Throwable {
        if (method.isDefault()) {
            return super.invoke(proxy, method, args);
        }

        SelectProvider selectProvider = method.getAnnotation(SelectProvider.class);
        if (selectProvider != null) {
            Class<?> provider = selectProvider.value() == void.class ? selectProvider.type() : selectProvider.value();
            if (MybatisSQLProvider.class.isAssignableFrom(provider)) {
                if (MAP_WITH_KEY_METHOD_NAME.equals(method.getName())) {
                    return mapWithKey(method, args);
                }
                return super.invoke(proxy, method, args);
            } else if (PreparedSQLProvider.class.isAssignableFrom(provider)) {

                return super.invoke(proxy, method, args);
            }
        }

        if (method.getName().equals(CURRENT_DB_TYPE_METHOD_NAME)) {
            return DbTypeUtil.getDbType(sqlSession.getConfiguration());
        } else if (method.isAnnotationPresent(Paging.class)) {

            return paging(method, args);
        } else if (method.getName().equals(DB_ADAPT_METHOD_NAME)) {
            Consumer<Object> consumer = (Consumer<Object>) args[0];
            DbSelectorCall dbSelector = new DbSelectorCall();
            consumer.accept(dbSelector);
            return dbSelector.dbExecute(DbTypeUtil.getDbType(sqlSession.getConfiguration()));
        } else if (method.getName().equals(WITH_SQL_SESSION_METHOD_NAME)) {
            if (args.length == 1) {
                Function<SqlSession, ?> function = (Function<SqlSession, ?>) args[0];
                return function.apply(this.sqlSession);
            }

            String statement;
            if (args.length == 4) {
                statement = XbatisGlobalConfig.getSingleMapperClass().getName() + "." + ((Class) args[0]).getSimpleName() + ":" + args[1];
            } else {
                if (args[0] instanceof String) {
                    statement = (String) args[0];
                    if (statement.startsWith(".")) {
                        statement = XbatisGlobalConfig.getSingleMapperClass().getName() + statement;
                    }
                } else {
                    statement = XbatisGlobalConfig.getSingleMapperClass().getName() + "." + ((Class) args[0]).getSimpleName() + ":" + args[1];
                }
            }

            if (args.length == 2) {
                BiFunction<String, SqlSession, ?> function = (BiFunction<String, SqlSession, ?>) args[1];
                return function.apply(statement, this.sqlSession);
            } else if (args.length == 3) {
                if (args[0] instanceof String) {
                    ThreeFunction<String, Object, SqlSession, ?> function = (ThreeFunction<String, Object, SqlSession, ?>) args[2];
                    return function.apply(statement, args[1], this.sqlSession);
                } else {
                    BiFunction<String, SqlSession, ?> function = (BiFunction<String, SqlSession, ?>) args[2];
                    return function.apply(statement, this.sqlSession);
                }
            } else if (args.length == 4) {
                ThreeFunction<String, Object, SqlSession, ?> function = (ThreeFunction<String, Object, SqlSession, ?>) args[3];
                return function.apply(statement, args[2], this.sqlSession);
            } else {
                throw new RuntimeException("NOT SUPPORTED");
            }
        }
        return super.invoke(proxy, method, args);

    }

    private <K, V> Map<K, V> mapWithKey(Method method, Object[] args) {
        MapKeySQLCmdQueryContext queryContext = (MapKeySQLCmdQueryContext) args[0];
        String statementId = mapperInterface.getName() + "." + method.getName();
        return sqlSession.selectMap(statementId, queryContext, queryContext.getKey());
    }

    private Object paging(Method method, Object[] args) {
        ParamNameResolver paramNameResolver;
        try {
            if (PARAM_NAME_RESOLVER_CONSTRUCTOR_PARAM_CNT == 2) {
                paramNameResolver = (ParamNameResolver) PARAM_NAME_RESOLVER_CONSTRUCTOR.newInstance(this.sqlSession.getConfiguration(), method);
            } else {
                paramNameResolver = (ParamNameResolver) PARAM_NAME_RESOLVER_CONSTRUCTOR.newInstance(this.sqlSession.getConfiguration(), method, mapperInterface);
            }
        } catch (Exception e) {
            throw new RuntimeException(e);
        }

        Object params = paramNameResolver.getNamedParams(args);
        String statementId = mapperInterface.getName() + "." + method.getName();
        IPager<?> pager = (IPager) args[0];

        Boolean executeCount = pager.get(PagerField.IS_EXECUTE_COUNT);
        boolean returnPager = IPager.class.isAssignableFrom(method.getReturnType());
        if (!returnPager) {
            executeCount = false;
        }
        Integer size = pager.get(PagerField.SIZE);
        Integer count = null;
        List list;
        if ((executeCount == null || executeCount) && (size != null && size > -1)) {
            count = sqlSession.selectOne(statementId + "&count", params);
            count = Objects.isNull(count) ? 0 : count;
            if (count == 0) {
                list = new ArrayList<>();
            } else {
                list = sqlSession.selectList(statementId + "&list", params);
            }
        } else {
            list = sqlSession.selectList(statementId + "&list", params);
        }

        if (!returnPager) {
            return list;
        }

        if ((executeCount == null || executeCount) && (size == null || size < 0)) {
            count = list.size();
        }
        pager.set(PagerField.RESULTS, list);
        pager.set(PagerField.TOTAL, count);
        return pager;
    }


}
