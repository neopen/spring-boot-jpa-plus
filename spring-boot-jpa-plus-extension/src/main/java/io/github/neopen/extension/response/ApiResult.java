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

import lombok.Data;

import java.util.*;

/**
 * 通用 API 响应对象。
 *
 * <p>1.0.0 起由 {@code Json} 更名为 {@code ApiResult}，避免与 JSON 相关类型通配导入时冲突，
 * 并将静态工厂方法统一为 {@code ok} / {@code fail} 风格：原 {@code getJson(boolean)} 对应
 * {@link #of(boolean)}，原 {@code getSucc} / {@code getSuccs} / {@code getError} 分别对应
 * {@code ok} / {@code okList} / {@code fail} 重载。</p>
 *
 * @param <V> 响应数据类型
 *
 * @author neopen
 * @since 1.0.0
 * @see <a href="https://github.com/neopen/spring-boot-jpa-plus">GitHub 源码</a>
 * @see <a href="https://jpa.helpenx.com">官网</a>
 */
@Data
@SuppressWarnings("all")
public class ApiResult<V> {

    /** 总记录数，主要用于分页响应。 */
    private Long count;

    /** 响应数据。 */
    private V data;

    /** 请求是否成功。 */
    private boolean success;

    /** 业务响应编码。 */
    private Integer code;

    /** 响应消息。 */
    private String message;

    /**
     * 创建空响应。
     */
    public ApiResult() {
    }

    /**
     * 创建不含数据的成功响应。
     *
     * @param <T> 响应数据类型
     * @return 成功响应
     */
    public static <T> ApiResult<T> ok() {
        return ok(null);
    }

    /**
     * 创建包含数据的成功响应。
     *
     * @param <T>  响应数据类型
     * @param data 响应数据
     * @return 成功响应
     */
    public static <T> ApiResult<T> ok(T data) {
        return ok(data, "成功");
    }

    /**
     * 创建列表数据成功响应。
     *
     * @param <T>  响应数据类型
     * @param data 响应数据；为 {@code null} 时使用空列表
     * @return 成功响应
     */
    public static <T> ApiResult<T> okList(T data) {
        return ok(data == null ? (T) new ArrayList<>(0) : data, "成功");
    }

    /**
     * 创建包含自定义消息的成功响应。
     *
     * @param <T>     响应数据类型
     * @param data    响应数据
     * @param message 成功消息
     * @return 成功响应
     */
    public static <T> ApiResult<T> ok(T data, String message) {
        return ok(message, 0, data, null);
    }

    /**
     * 创建包含总记录数的成功响应。
     *
     * @param <T>   响应数据类型
     * @param data  响应数据；为 {@code null} 时使用空列表
     * @param count 总记录数
     * @return 成功响应
     */
    public static <T> ApiResult<T> ok(T data, long count) {
        return ok(
                "成功",
                0,
                data == null ? (T) new ArrayList<>(0) : data,
                count
        );
    }

    /**
     * 创建完整字段的成功响应。
     *
     * @param <T>     响应数据类型
     * @param message 成功消息
     * @param code    业务响应编码
     * @param data    响应数据
     * @param count   总记录数
     * @return 成功响应
     */
    public static <T> ApiResult<T> ok(
            String message,
            Integer code,
            T data,
            Long count) {

        ApiResult<T> resultData = new ApiResult<T>();
        resultData.setCode(code);
        resultData.setMessage(message);
        resultData.setData(data);
        resultData.setCount(count);
        resultData.setSuccess(true);
        return resultData;
    }

    /**
     * 创建默认失败响应。
     *
     * @param <T> 响应数据类型
     * @return 失败响应
     */
    public static <T> ApiResult<T> fail() {
        return fail("失败");
    }

    /**
     * 创建包含自定义消息的失败响应。
     *
     * @param <T>     响应数据类型
     * @param message 失败消息
     * @return 失败响应
     */
    public static <T> ApiResult<T> fail(String message) {
        return fail(message, -1);
    }

    /**
     * 创建包含消息和编码的失败响应。
     *
     * @param <T>     响应数据类型
     * @param message 失败消息
     * @param code    业务响应编码
     * @return 失败响应
     */
    public static <T> ApiResult<T> fail(String message, Integer code) {
        ApiResult<T> resultData = new ApiResult<T>();
        resultData.setCode(code);
        resultData.setMessage(message);
        resultData.setSuccess(false);
        return resultData;
    }

    /**
     * 根据操作结果创建响应。
     *
     * @param <T>    响应数据类型
     * @param result 操作是否成功
     * @return 与操作结果对应的响应
     */
    public static <T> ApiResult<T> of(boolean result) {
        ApiResult<T> resultData = new ApiResult<T>();
        resultData.setCode(result ? 0 : -1);
        resultData.setMessage(result ? "成功" : "操作失败");
        resultData.setSuccess(result);
        return resultData;
    }

    /**
     * 根据输入类型返回空值占位对象。
     *
     * <p>集合返回空列表，映射返回空映射，其他情况返回空字符串。</p>
     *
     * @param <V> 数据类型
     * @param v   原始数据
     * @return 与输入类型对应的空值占位对象
     */
    @SuppressWarnings("unchecked")
    public static <V> V sayClass(V v) {
        if (v == null)
            v = (V) new String();
        else if (v instanceof Collection<?>) {
            v = (V) new ArrayList<>(0);
        } else if (v instanceof Map<?, ?>) {
            v = (V) new HashMap<>(0);
        } else if (v instanceof Set<?>) {
            v = (V) new HashSet<>(0);
        } else
            v = (V) new String();

        return v;
    }

}
