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
package io.github.neopen.core.persistence.dialect;

import java.util.Map;

/**
 * H2 方言集成测试。
 *
 * <p>在没有 Docker 的开发环境中执行与 MySQL / PostgreSQL 相同的
 * JPA 场景，用于验证测试逻辑与真实数据库交互。</p>
 */
class H2DialectIntegrationTest extends AbstractDialectIntegrationTest {

    /**
     * 提供 H2 内存数据库连接信息。
     *
     * @return JDBC 连接属性
     */
    @Override
    protected Map<String, Object> connectionProperties() {
        return Map.of(
                "jakarta.persistence.jdbc.driver",
                "org.h2.Driver",
                "jakarta.persistence.jdbc.url",
                "jdbc:h2:mem:jpa-plus-dialect;DB_CLOSE_DELAY=-1",
                "jakarta.persistence.jdbc.user",
                "sa",
                "jakarta.persistence.jdbc.password",
                ""
        );
    }
}
