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

import java.util.List;

/**
 * 默认 API 分页响应工厂。
 *
 * <p>使用项目统一的 {@link ApiResult} 作为响应结构；总记录数不小于 0
 * 的校验统一由 {@link ApiPageConverter} 完成，本类不做重复校验。</p>
 *
 * <p>1.0.0 起由 {@code DefaultApiPageResponseFactory} 更名为
 * {@code DefaultApiPageResponseFactory}。</p>
 *
 * @author neopen
 * @since 1.0.0
 * @see <a href="https://github.com/neopen/spring-boot-jpa-plus">GitHub 源码</a>
 * @see <a href="https://jpa.helpenx.com">官网</a>
 */
public class DefaultApiPageResponseFactory
        implements ApiPageResponseFactory {

    /**
     * 创建默认实例。
     */
    public DefaultApiPageResponseFactory() {
    }

    /** {@inheritDoc} */
    @Override
    public <V> ApiResult<List<V>> create(
            List<V> data,
            long total) {

        return ApiResult.ok(data, total);
    }
}
