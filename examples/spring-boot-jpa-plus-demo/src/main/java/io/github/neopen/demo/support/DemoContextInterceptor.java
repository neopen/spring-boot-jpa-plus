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

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * 演示上下文拦截器。
 *
 * <p>从请求头读取租户与部门标识并写入 {@link DemoContext}，
 * 请求完成后统一清理，避免线程复用导致上下文串扰。</p>
 *
 * @author neopen
 * @see <a href="https://github.com/neopen/spring-boot-jpa-plus">GitHub 源码</a>
 * @see <a href="https://jpa.helpenx.com">官网</a>
 */
public class DemoContextInterceptor implements HandlerInterceptor {

    /** 租户请求头。 */
    public static final String HEADER_TENANT = "X-Demo-Tenant";

    /** 部门请求头。 */
    public static final String HEADER_DEPT = "X-Demo-Dept";

    /** {@inheritDoc} */
    @Override
    public boolean preHandle(
            HttpServletRequest request,
            HttpServletResponse response,
            Object handler
    ) {
        String tenant = request.getHeader(HEADER_TENANT);
        String rawDept = request.getHeader(HEADER_DEPT);

        Long deptId = null;
        if (rawDept != null && !rawDept.isBlank()) {
            deptId = Long.valueOf(rawDept);
        }

        DemoContext.setTenant(
                tenant == null || tenant.isBlank()
                        ? DemoContext.DEFAULT_TENANT
                        : tenant
        );
        if (deptId != null) {
            DemoContext.setDeptId(deptId);
        }

        return true;
    }

    /** {@inheritDoc} */
    @Override
    public void afterCompletion(
            HttpServletRequest request,
            HttpServletResponse response,
            Object handler,
            Exception ex
    ) {
        DemoContext.clear();
    }
}
