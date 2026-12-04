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
import cn.xbatis.core.exception.NotTableClassException;
import cn.xbatis.core.mybatis.mapper.BasicMapper;
import cn.xbatis.core.mybatis.mapper.MybatisMapper;
import cn.xbatis.core.mybatis.mapping.ResultMapUtils;
import cn.xbatis.core.util.GenericUtil;
import cn.xbatis.db.annotations.Table;
import org.apache.ibatis.binding.BindingException;
import org.apache.ibatis.binding.MapperProxyFactory;
import org.apache.ibatis.binding.MapperRegistry;
import org.apache.ibatis.builder.annotation.MapperAnnotationBuilder;
import org.apache.ibatis.io.ResolverUtil;
import org.apache.ibatis.logging.Log;
import org.apache.ibatis.logging.LogFactory;
import org.apache.ibatis.logging.nologging.NoLoggingImpl;
import org.apache.ibatis.session.Configuration;
import org.apache.ibatis.session.SqlSession;

import java.lang.reflect.Field;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.LockSupport;


public class XbatisMapperRegistry extends MapperRegistry {

    protected final Map<Class<?>, MapperProxyFactory<?>> knownMappers;
    private final MybatisConfiguration config;
    private ThreadPoolExecutor loadExecutor;
    private final long initTime = System.currentTimeMillis();

    public XbatisMapperRegistry(MybatisConfiguration config) {
        super(config);
        this.config = config;
        this.knownMappers = getKnownMappers(getOldMapperRegistry(config));
        if (this.config.isAsyncInit()) {
            loadExecutor = new ThreadPoolExecutor(
                    3,                  // corePoolSize = 0，核心线程也不常驻
                    3,                             // maximumPoolSize
                    60, TimeUnit.SECONDS,          // 空闲 60 秒后回收
                    new LinkedBlockingQueue<>(),    // 任务队列
                    new ThreadPoolExecutor.CallerRunsPolicy()
            );
            loadExecutor.allowCoreThreadTimeOut(true);
            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                loadExecutor.shutdownNow();
            }));
        }
    }

    private static MapperRegistry getOldMapperRegistry(Configuration configuration) {
        Field mapperRegistryField;
        try {
            mapperRegistryField = Configuration.class.getDeclaredField("mapperRegistry");
            mapperRegistryField.setAccessible(true);
            return (MapperRegistry) mapperRegistryField.get(configuration);
        } catch (IllegalAccessException e) {
            throw new RuntimeException(e);
        } catch (NoSuchFieldException e) {
            throw new RuntimeException(e);
        }
    }

    private static Map<Class<?>, MapperProxyFactory<?>> getKnownMappers(MapperRegistry mapperRegistry) {
        try {
            Field knownMappersField = MapperRegistry.class.getDeclaredField("knownMappers");
            knownMappersField.setAccessible(true);
            return (Map<Class<?>, MapperProxyFactory<?>>) knownMappersField.get(mapperRegistry);
        } catch (IllegalAccessException e) {
            throw new RuntimeException(e);
        } catch (NoSuchFieldException e) {
            throw new RuntimeException(e);
        }
    }

    public <T> void parseMapper(Class<T> type) {
        boolean loadCompleted = false;
        try {
            //现在加载实体的ResultMap
            if (MybatisMapper.class.isAssignableFrom(type)) {
                List<Class<?>> list = GenericUtil.getGenericInterfaceClass(type);
                Optional<Class<?>> entityOptional = list.stream().filter(item -> item.isAnnotationPresent(Table.class)).findFirst();
                if (!entityOptional.isPresent()) {
                    if (list.size() != 1) {
                        throw new RuntimeException(type + " did not add a generic");
                    } else {
                        throw new NotTableClassException(list.get(0));
                    }
                }
                ResultMapUtils.addAndGetResultMap(config, entityOptional.get());
            }

            MapperAnnotationBuilder parser = new MapperAnnotationBuilder(config, type);
            parser.parse();

            if (BasicMapper.class.isAssignableFrom(type)) {
                // 移除一开始注册是单mapper
                if (type != BasicMapper.class) {
                    XbatisGlobalConfig.setSingleMapperClass((Class<? extends BasicMapper>) type);
                    this.knownMappers.remove(BasicMapper.class);
                }
                // 清空多余的resultMap
                this.config.clearBasicMapperResultMap(type);
            }

            loadCompleted = true;
        } finally {
            if (!loadCompleted) {
                knownMappers.remove(type);
            }
        }
    }

    public <T> MapperProxyFactory<T> getMapperProxyFactory(Class<T> type) {
        if (MybatisMapper.class.isAssignableFrom(type)) {
            return new MybatisMapperProxyFactory<>(type);
        } else if (BasicMapper.class.isAssignableFrom(type)) {
            return new BasicMapperProxyFactory(type);
        }
        return new MapperProxyFactory<>(type);
    }

    @Override
    public <T> void addMapper(Class<T> type) {
        this.addMapper(type, config.isAsyncInit());
    }

    /**
     * 支持异步 解析mapper方法
     *
     * @param type  Mapper class
     * @param async 是否异步
     * @param <T>   Mapper 类型
     */
    private <T> void addMapper(Class<T> type, boolean async) {
        if (!type.isInterface()) {
            return;
        }
        if (this.hasMapper(type)) {
            throw new BindingException("Type " + type + " is already known to the MapperRegistry.");
        }

        if (BasicMapper.class.isAssignableFrom(type)) {
            // BasicMapper 不异步
            async = false;
        }

        if (!async) {
            knownMappers.put(type, getMapperProxyFactory(type));
            parseMapper(type);
            return;
        }

        knownMappers.put(type, getMapperProxyFactory(type));
        if (async) {
            Runnable runnable = () -> {
                try {
                    parseMapper(type);
                } catch (Exception e) {
                    Log log = LogFactory.getLog(XbatisMapperRegistry.class);
                    if (log instanceof NoLoggingImpl) {
                        System.err.println("解析Mapper：" + type + "异常");
                        e.printStackTrace();
                    } else {
                        log.error("解析Mapper：" + type + "异常", e);
                    }
                    System.exit(1);
                }
            };
            if (loadExecutor == null) {
                CompletableFuture.runAsync(runnable);
            } else {
                CompletableFuture.runAsync(runnable, loadExecutor);
            }
        }
    }

    /**
     * 如果加载中20秒还未初始化完 就不管了
     *
     * @param mappedStatementId
     */
    public void checkAndWait(String mappedStatementId, boolean validateIncompleteStatements) {
        //启动3分钟后 不管了 按原来的走
        if (System.currentTimeMillis() - initTime > 3 * 60 * 1000L) {
            return;
        }
        if (config.hasStatement(mappedStatementId, validateIncompleteStatements)) {
            return;
        }
        if (mappedStatementId.endsWith("_COUNT")) {
            //忽略pageHelper count Statement
            return;
        }
        checkAndWait(mappedStatementId, 1);
    }

    private void checkAndWait(String mappedStatementId, int checkTimes) {
        if (config.hasStatement(mappedStatementId, false)) {
            return;
        }
        if (checkTimes > 1000) {
            return;
        }
        LockSupport.parkNanos(TimeUnit.MILLISECONDS.toNanos(20));
        checkAndWait(mappedStatementId, ++checkTimes);
    }

    @Override
    public void addMappers(String packageName, Class<?> superType) {
        ResolverUtil<Class<?>> resolverUtil = new ResolverUtil<>();
        resolverUtil.find(new ResolverUtil.IsA(superType), packageName);
        Set<Class<? extends Class<?>>> mapperSet = resolverUtil.getClasses();
        for (Class<?> mapperClass : mapperSet) {
            addMapper(mapperClass, this.config.isAsyncInit());
        }
    }

    @Override
    public <T> T getMapper(Class<T> type, SqlSession sqlSession) {
        final MapperProxyFactory<T> mapperProxyFactory = (MapperProxyFactory<T>) knownMappers.get(type);
        if (mapperProxyFactory == null) {
            throw new BindingException("Type " + type + " is not known to the MapperRegistry.");
        }
        try {
            return mapperProxyFactory.newInstance(sqlSession);
        } catch (Exception e) {
            throw new BindingException("Error getting mapper instance. Cause: " + e, e);
        }
    }

    @Override
    public void addMappers(String packageName) {
        this.addMappers(packageName, Object.class);
    }

    @Override
    public <T> boolean hasMapper(Class<T> type) {
        return knownMappers.containsKey(type);
    }

    @Override
    public Collection<Class<?>> getMappers() {
        return Collections.unmodifiableCollection(knownMappers.keySet());
    }
}
