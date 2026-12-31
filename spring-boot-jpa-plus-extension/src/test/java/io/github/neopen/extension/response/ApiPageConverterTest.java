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
package io.github.neopen.extension.response;

import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * {@link ApiPageConverter} 与 {@link DefaultApiPageResponseFactory} 单元测试。
 */
class ApiPageConverterTest {

    /**
     * 默认工厂实例。
     */
    private final DefaultApiPageResponseFactory factory =
            new DefaultApiPageResponseFactory();

    /**
     * 转换器实例。
     */
    private final ApiPageConverter converter = new ApiPageConverter(factory);

    /**
     * 验证列表加总数转换结果。
     */
    @Test
    void shouldConvertListWithTotal() {
        ApiResult<List<String>> result = converter.convert(List.of("a", "b"), 5L);

        assertThat(result.isSuccess()).isTrue();
        assertThat(result.getData()).containsExactly("a", "b");
        assertThat(result.getCount()).isEqualTo(5L);
    }

    /**
     * 验证空数据列表按空列表处理。
     */
    @Test
    void shouldTreatNullDataAsEmptyList() {
        ApiResult<List<String>> result = converter.convert(null, 0L);

        assertThat(result.getData()).isNotNull().isEmpty();
        assertThat(result.getCount()).isEqualTo(0L);
    }

    /**
     * 验证 Spring Data 分页对象转换。
     */
    @Test
    void shouldConvertSpringPage() {
        Page<String> page = new PageImpl<>(
                List.of("a"),
                PageRequest.of(0, 10),
                12L
        );

        ApiResult<List<String>> result = converter.convert(page);

        assertThat(result.getData()).containsExactly("a");
        assertThat(result.getCount()).isEqualTo(12L);
    }

    /**
     * 验证空分页对象与空响应。
     */
    @Test
    void shouldReturnEmptyResponse() {
        ApiResult<List<String>> fromNullPage = converter.convert((Page<String>) null);
        assertThat(fromNullPage.isSuccess()).isTrue();
        assertThat(fromNullPage.getData()).isNotNull().isEmpty();
        assertThat(fromNullPage.getCount()).isEqualTo(0L);

        ApiResult<List<String>> empty = converter.empty();
        assertThat(empty.getData()).isNotNull().isEmpty();
        assertThat(empty.getCount()).isEqualTo(0L);
    }

    /**
     * 验证总记录数为负数时抛出异常。
     */
    @Test
    void shouldRejectNegativeTotal() {
        assertThatThrownBy(() -> converter.convert(Collections.emptyList(), -1L))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("总记录数");
    }

    /**
     * 验证响应工厂不能为空。
     */
    @Test
    void shouldRejectNullFactory() {
        assertThatThrownBy(() -> new ApiPageConverter(null))
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("responseFactory");
    }

    /**
     * 验证转换器把校验后的数据委托给自定义工厂。
     */
    @Test
    void shouldDelegateToCustomFactory() {
        AtomicReference<List<String>> received = new AtomicReference<>();
        AtomicReference<Long> total = new AtomicReference<>();
        ApiPageConverter custom = new ApiPageConverter(new ApiPageResponseFactory() {
            @Override
            public <V> ApiResult<List<V>> create(List<V> data, long count) {
                received.set((List<String>) data);
                total.set(count);
                return ApiResult.ok(data, count);
            }
        });

        custom.convert(List.of("x"), 1L);

        assertThat(received.get()).containsExactly("x");
        assertThat(total.get()).isEqualTo(1L);
    }
}
