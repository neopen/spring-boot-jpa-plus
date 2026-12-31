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
package io.github.neopen.demo.controller;

import io.github.neopen.core.exception.JpaPlusException;
import io.github.neopen.extension.response.JsonResult;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * 参数映射示例异常处理。
 *
 * <p>把日期校验等切面抛出的 {@link JpaPlusException} 转换为统一的
 * JSON 错误响应，避免示例接口直接返回 500。</p>
 *
 * @author neopen
 * @see <a href="https://github.com/neopen/spring-boot-jpa-plus">GitHub 源码</a>
 * @see <a href="https://jpa.helpenx.com">官网</a>
 */
@RestControllerAdvice(assignableTypes = ConvertDemoController.class)
public class ConvertDemoExceptionHandler {

    /**
     * 处理参数映射相关异常。
     *
     * @param ex 异常
     * @return 错误响应
     */
    @ExceptionHandler(JpaPlusException.class)
    public JsonResult<Void> handle(JpaPlusException ex) {
        return JsonResult.getError(ex.getMessage());
    }
}
