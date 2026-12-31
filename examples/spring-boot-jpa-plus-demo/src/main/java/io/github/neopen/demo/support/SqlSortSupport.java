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
package io.github.neopen.demo.support;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 原生 SQL 分页排序辅助工具。
 *
 * <p>将 Spring Data 排序中的实体属性转换为数据库列名。</p>
 *
 * @author neopen
 * @see <a href="https://github.com/neopen/spring-boot-jpa-plus">GitHub 源码</a>
 * @see <a href="https://jpa.helpenx.com">官网</a>
 */
public final class SqlSortSupport {

    /** 工具类不允许实例化。 */
    private SqlSortSupport() {
    }

    /**
     * 将 Spring Data 排序中的实体属性转换为数据库列。
     *
     * @param pageable      原分页请求
     * @param columnMapping 实体属性到数据库列名的映射
     * @return 转换排序后的分页请求
     */
    public static PageRequest withSqlSort(
            PageRequest pageable,
            Map<String, String> columnMapping
    ) {
        if (pageable.getSort().isUnsorted()) {
            return pageable;
        }

        List<Sort.Order> orders = new ArrayList<>();

        for (Sort.Order order : pageable.getSort()) {
            orders.add(new Sort.Order(
                    order.getDirection(),
                    columnMapping.getOrDefault(
                            order.getProperty(),
                            order.getProperty()
                    )
            ));
        }

        return PageRequest.of(
                pageable.getPageNumber(),
                pageable.getPageSize(),
                Sort.by(orders)
        );
    }
}
