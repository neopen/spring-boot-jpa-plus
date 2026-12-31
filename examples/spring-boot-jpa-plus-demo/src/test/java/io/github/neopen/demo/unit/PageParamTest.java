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
package io.github.neopen.demo.unit;

import io.github.neopen.demo.bean.entity.Product;
import io.github.neopen.demo.bean.param.PageParam;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * {@link PageParam} 单元测试。
 */
class PageParamTest {

    /**
     * 验证默认分页参数转换。
     */
    @Test
    void shouldUseDefaultPagingAndSort() {
        PageParam param = new PageParam();

        PageRequest request = param.pageRequest(Product.class);

        assertThat(request.getPageNumber()).isZero();
        assertThat(request.getPageSize()).isEqualTo(10);
        assertThat(request.getSort()).isEqualTo(Sort.by(Sort.Direction.DESC, "id"));
    }

    /**
     * 验证自定义分页与排序转换。
     */
    @Test
    void shouldConvertCustomPagingAndSort() {
        PageParam param = new PageParam();
        param.setStart(3);
        param.setLimit(20);
        param.setSort("unitPrice");
        param.setOrder(1);

        PageRequest request = param.pageRequest(Product.class);

        assertThat(request.getPageNumber()).isEqualTo(2);
        assertThat(request.getPageSize()).isEqualTo(20);
        assertThat(request.getSort()).isEqualTo(Sort.by(Sort.Direction.ASC, "unitPrice"));
    }

    /**
     * 验证页码小于 1 时按第一页处理。
     */
    @Test
    void shouldClampPageNumberToFirstPage() {
        PageParam param = new PageParam();
        param.setStart(0);

        assertThat(param.pageRequest(Product.class).getPageNumber()).isZero();
    }

    /**
     * 验证较小的每页数量回退到默认值。
     */
    @Test
    void shouldFallbackToDefaultSizeWhenTooSmall() {
        PageParam param = new PageParam();
        param.setLimit(3);

        assertThat(param.getLimit()).isEqualTo(PageParam.DEFAULT_ROW);
    }

    /**
     * 验证非法排序字段会被 core 分页校验拦截。
     */
    @Test
    void shouldRejectUnknownSortField() {
        PageParam param = new PageParam();
        param.setSort("notExists");

        assertThatThrownBy(() -> param.pageRequest(Product.class))
                .isInstanceOf(IllegalArgumentException.class);
    }

    /**
     * 验证超过 core 每页上限的分页大小会被拦截。
     */
    @Test
    void shouldRejectOversizedPage() {
        PageParam param = new PageParam();
        param.setLimit(501);

        assertThatThrownBy(() -> param.pageRequest(Product.class))
                .isInstanceOf(IllegalArgumentException.class);
    }

    /**
     * 验证无排序默认分页请求。
     */
    @Test
    void shouldBuildUnsortedDefaultPage() {
        PageParam param = new PageParam();
        param.setStart(2);
        param.setLimit(20);

        PageRequest request = param.defaultPage();

        assertThat(request.getPageNumber()).isEqualTo(1);
        assertThat(request.getPageSize()).isEqualTo(20);
        assertThat(request.getSort().isUnsorted()).isTrue();
    }
}
