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

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * {@link ApiResult} 单元测试。
 */
class ApiResultTest {

    /**
     * 验证 ok 系列工厂方法的成功标记、编码与数据。
     */
    @Test
    void shouldCreateSuccessResults() {
        ApiResult<Void> empty = ApiResult.ok();
        assertThat(empty.isSuccess()).isTrue();
        assertThat(empty.getCode()).isZero();
        assertThat(empty.getMessage()).isEqualTo("成功");
        assertThat(empty.getData()).isNull();
        assertThat(empty.getCount()).isNull();

        ApiResult<String> withData = ApiResult.ok("value");
        assertThat(withData.getData()).isEqualTo("value");

        ApiResult<List<String>> list = ApiResult.okList(null);
        assertThat(list.getData()).isNotNull().isEmpty();

        ApiResult<List<String>> values = ApiResult.okList(List.of("a"));
        assertThat(values.getData()).containsExactly("a");

        ApiResult<String> withMessage = ApiResult.ok("value", "已保存");
        assertThat(withMessage.getMessage()).isEqualTo("已保存");

        ApiResult<List<String>> page = ApiResult.ok(List.of("a"), 3L);
        assertThat(page.getData()).containsExactly("a");
        assertThat(page.getCount()).isEqualTo(3L);

        ApiResult<Integer> full = ApiResult.ok("完成", 200, 1, 2L);
        assertThat(full.getMessage()).isEqualTo("完成");
        assertThat(full.getCode()).isEqualTo(200);
        assertThat(full.getData()).isEqualTo(1);
        assertThat(full.getCount()).isEqualTo(2L);
    }

    /**
     * 验证 fail 系列工厂方法。
     */
    @Test
    void shouldCreateFailureResults() {
        ApiResult<Void> defaultFail = ApiResult.fail();
        assertThat(defaultFail.isSuccess()).isFalse();
        assertThat(defaultFail.getCode()).isEqualTo(-1);
        assertThat(defaultFail.getMessage()).isEqualTo("失败");

        ApiResult<Void> withMessage = ApiResult.fail("不存在");
        assertThat(withMessage.isSuccess()).isFalse();
        assertThat(withMessage.getMessage()).isEqualTo("不存在");

        ApiResult<Void> withCode = ApiResult.fail("参数错误", 400);
        assertThat(withCode.getCode()).isEqualTo(400);
    }

    /**
     * 验证按布尔结果创建响应。
     */
    @Test
    void shouldCreateResultFromBoolean() {
        ApiResult<Void> success = ApiResult.of(true);
        assertThat(success.isSuccess()).isTrue();
        assertThat(success.getCode()).isZero();
        assertThat(success.getMessage()).isEqualTo("成功");

        ApiResult<Void> failure = ApiResult.of(false);
        assertThat(failure.isSuccess()).isFalse();
        assertThat(failure.getCode()).isEqualTo(-1);
        assertThat(failure.getMessage()).isEqualTo("操作失败");
    }

    /**
     * 验证空值占位对象创建。
     */
    @Test
    void shouldCreateEmptyPlaceholderByType() {
        assertThat(ApiResult.sayClass(List.of("a"))).isEmpty();
        assertThat(ApiResult.sayClass(Map.of("k", "v"))).isEmpty();
        assertThat((Object) ApiResult.sayClass("text")).isEqualTo("");
    }
}
