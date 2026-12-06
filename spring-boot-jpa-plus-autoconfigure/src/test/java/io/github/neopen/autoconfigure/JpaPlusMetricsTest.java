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

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@link JpaPlusMetrics} 与 {@link SlowSqlMetricsDataSource} 单元测试。
 */
class JpaPlusMetricsTest {

    /**
     * 验证路由次数按目标计数。
     */
    @Test
    void shouldCountRoutesByTarget() {
        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        JpaPlusMetrics metrics = new JpaPlusMetrics(registry);

        metrics.recordRoute("read");
        metrics.recordRoute("read");
        metrics.recordRoute(null);

        assertThat(registry.get("jpa.plus.datasource.routes")
                .tag("target", "read")
                .counter()
                .count()).isEqualTo(2.0);

        assertThat(registry.get("jpa.plus.datasource.routes")
                .tag("target", "default")
                .counter()
                .count()).isEqualTo(1.0);
    }

    /**
     * 验证慢 SQL 按语句类型计数。
     */
    @Test
    void shouldCountSlowSqlByType() {
        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        JpaPlusMetrics metrics = new JpaPlusMetrics(registry);

        metrics.recordSlowSql("select * from orders");
        metrics.recordSlowSql(null);

        assertThat(registry.get("jpa.plus.sql.slow")
                .tag("type", "SELECT")
                .counter()
                .count()).isEqualTo(1.0);

        assertThat(registry.get("jpa.plus.sql.slow")
                .tag("type", "UNKNOWN")
                .counter()
                .count()).isEqualTo(1.0);
    }

    /**
     * 验证超过阈值的语句计入慢 SQL。
     *
     * @throws SQLException 执行语句失败时抛出
     */
    @Test
    void shouldRecordSlowStatement() throws SQLException {
        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        JpaPlusMetrics metrics = new JpaPlusMetrics(registry);
        DataSource dataSource = mock(DataSource.class);
        Connection connection = mock(Connection.class);
        PreparedStatement statement = mock(PreparedStatement.class);

        when(dataSource.getConnection()).thenReturn(connection);
        when(connection.prepareStatement("select 1"))
                .thenReturn(statement);
        when(statement.executeQuery()).thenAnswer(invocation -> {
            Thread.sleep(20L);
            return null;
        });

        SlowSqlMetricsDataSource metricsDataSource =
                new SlowSqlMetricsDataSource(dataSource, metrics, 1L);

        try (Connection acquired = metricsDataSource.getConnection();
             PreparedStatement prepared =
                     acquired.prepareStatement("select 1")) {
            prepared.executeQuery();
        }

        assertThat(registry.get("jpa.plus.sql.slow")
                .tag("type", "SELECT")
                .counter()
                .count()).isEqualTo(1.0);
    }

    /**
     * 验证未超过阈值的语句不计入慢 SQL。
     *
     * @throws SQLException 执行语句失败时抛出
     */
    @Test
    void shouldSkipFastStatement() throws SQLException {
        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        JpaPlusMetrics metrics = new JpaPlusMetrics(registry);
        DataSource dataSource = mock(DataSource.class);
        Connection connection = mock(Connection.class);
        PreparedStatement statement = mock(PreparedStatement.class);

        when(dataSource.getConnection()).thenReturn(connection);
        when(connection.prepareStatement("select 1"))
                .thenReturn(statement);

        SlowSqlMetricsDataSource metricsDataSource =
                new SlowSqlMetricsDataSource(
                        dataSource,
                        metrics,
                        60_000L
                );

        try (Connection acquired = metricsDataSource.getConnection();
             PreparedStatement prepared =
                     acquired.prepareStatement("select 1")) {
            prepared.executeQuery();
        }

        assertThat(registry.find("jpa.plus.sql.slow").counter()).isNull();
    }

    /**
     * 验证空注册表被拒绝。
     */
    @Test
    void shouldRejectNullRegistry() {
        assertThatThrownBy(() -> new JpaPlusMetrics(null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("MeterRegistry");
    }

    /**
     * 验证指标自动配置默认不注册，开启后绑定阈值并注册核心 Bean。
     */
    @Test
    void shouldRegisterAutoConfigurationOnlyWhenEnabled() {
        ApplicationContextRunner runner = new ApplicationContextRunner()
                .withConfiguration(AutoConfigurations.of(
                        JpaPlusMetricsAutoConfiguration.class
                ))
                .withBean(
                        MeterRegistry.class,
                        () -> new SimpleMeterRegistry()
                );

        runner.run(context -> assertThat(context)
                .doesNotHaveBean(JpaPlusMetrics.class));

        runner.withPropertyValues(
                        "neopen.jpa.metrics.enabled=true",
                        "neopen.jpa.metrics.slow-threshold-ms=250"
                )
                .run(context -> {
                    assertThat(context).hasSingleBean(JpaPlusMetrics.class);
                    assertThat(context).hasSingleBean(
                            JpaPlusMetricsBeanPostProcessor.class
                    );
                    assertThat(context.getBean(JpaPlusProperties.class)
                            .getMetrics()
                            .getSlowThresholdMs())
                            .isEqualTo(250L);
                });
    }

    /**
     * 验证普通数据源被包装，非数据源 Bean 保持不变。
     */
    @Test
    @SuppressWarnings("unchecked")
    void shouldWrapDataSourceOnlyOnce() {
        JpaPlusMetrics metrics = new JpaPlusMetrics(
                new SimpleMeterRegistry()
        );
        ObjectProvider<JpaPlusMetrics> provider = mock(ObjectProvider.class);
        DataSource dataSource = mock(DataSource.class);
        Object other = new Object();

        when(provider.getIfAvailable()).thenReturn(metrics);

        JpaPlusMetricsBeanPostProcessor processor =
                new JpaPlusMetricsBeanPostProcessor(provider, 1000L);

        Object wrapped = processor.postProcessAfterInitialization(
                dataSource,
                "dataSource"
        );

        assertThat(wrapped).isInstanceOf(SlowSqlMetricsDataSource.class);
        assertThat(processor.postProcessAfterInitialization(
                wrapped,
                "dataSource"
        )).isSameAs(wrapped);
        assertThat(processor.postProcessAfterInitialization(
                other,
                "other"
        )).isSameAs(other);
    }

    /**
     * 验证指标 Bean 尚未就绪时不包装数据源。
     */
    @Test
    @SuppressWarnings("unchecked")
    void shouldLeaveDataSourceUntouchedWithoutMetrics() {
        ObjectProvider<JpaPlusMetrics> provider = mock(ObjectProvider.class);
        DataSource dataSource = mock(DataSource.class);

        when(provider.getIfAvailable()).thenReturn(null);

        JpaPlusMetricsBeanPostProcessor processor =
                new JpaPlusMetricsBeanPostProcessor(provider, 1000L);

        assertThat(processor.postProcessAfterInitialization(
                dataSource,
                "dataSource"
        )).isSameAs(dataSource);
    }

    /**
     * 验证路由数据源直接注入指标而不是再次包装。
     */
    @Test
    @SuppressWarnings("unchecked")
    void shouldBindMetricsToRoutingDataSource() {
        JpaPlusMetrics metrics = new JpaPlusMetrics(
                new SimpleMeterRegistry()
        );
        ObjectProvider<JpaPlusMetrics> provider = mock(ObjectProvider.class);
        JpaPlusRoutingDataSource routing = mock(
                JpaPlusRoutingDataSource.class
        );

        when(provider.getIfAvailable()).thenReturn(metrics);

        JpaPlusMetricsBeanPostProcessor processor =
                new JpaPlusMetricsBeanPostProcessor(provider, 1000L);

        assertThat(processor.postProcessAfterInitialization(
                routing,
                "routingDataSource"
        )).isSameAs(routing);
        verify(routing).setMetrics(metrics);
    }
}
