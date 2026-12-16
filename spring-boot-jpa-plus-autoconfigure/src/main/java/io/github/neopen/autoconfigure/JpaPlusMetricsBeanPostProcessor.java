/*
 * Copyright 2026 neopen (余一叶知秋尽)
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package io.github.neopen.autoconfigure;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.config.BeanPostProcessor;

import javax.sql.DataSource;

/**
 * 把指标绑定到数据源相关的 Bean。
 *
 * <p>对路由数据源设置指标收集器，对普通数据源套上
 * {@link SlowSqlMetricsDataSource}。已经在最外层的装饰数据源不会被
 * 重复包装。</p>
 *
 * <p><strong>内部实现，不承诺兼容</strong>：由自动装配注册，
 * 升级时可能调整或移除，业务代码不应直接依赖。</p>
 *
 * @author neopen
 * @since 0.7.0
 * @see JpaPlusMetrics
 * @see SlowSqlMetricsDataSource
 * @see <a href="https://github.com/neopen/spring-boot-jpa-plus">GitHub 源码</a>
 * @see <a href="https://jpa.helpenx.com">官网</a>
 */
public class JpaPlusMetricsBeanPostProcessor
        implements BeanPostProcessor {

    /** 指标收集器提供者。 */
    private final ObjectProvider<JpaPlusMetrics> metricsProvider;

    /** 慢 SQL 阈值毫秒数。 */
    private final long slowThresholdMs;

    /**
     * 创建指标后处理器。
     *
     * @param metricsProvider 指标收集器提供者
     * @param slowThresholdMs 慢 SQL 阈值毫秒数
     */
    public JpaPlusMetricsBeanPostProcessor(
            ObjectProvider<JpaPlusMetrics> metricsProvider,
            long slowThresholdMs
    ) {
        this.metricsProvider = metricsProvider;
        this.slowThresholdMs = slowThresholdMs;
    }

    /**
     * 为数据源绑定指标。
     *
     * @param bean     Bean 实例
     * @param beanName Bean 名称
     * @return 处理后的 Bean
     */
    @Override
    public Object postProcessAfterInitialization(
            Object bean,
            String beanName
    ) {
        if (bean instanceof JpaPlusRoutingDataSource routing) {
            JpaPlusMetrics metrics = metricsProvider.getIfAvailable();

            if (metrics != null) {
                routing.setMetrics(metrics);
            }

            return bean;
        }

        if (bean instanceof DataSource dataSource
                && !(bean instanceof SlowSqlMetricsDataSource)) {
            JpaPlusMetrics metrics = metricsProvider.getIfAvailable();

            if (metrics == null) {
                return bean;
            }

            return new SlowSqlMetricsDataSource(
                    dataSource,
                    metrics,
                    slowThresholdMs
            );
        }

        return bean;
    }
}
