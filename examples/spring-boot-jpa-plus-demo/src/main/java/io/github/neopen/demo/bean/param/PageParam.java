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
package io.github.neopen.demo.bean.param;

import io.github.neopen.core.persistence.page.PageParams;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import org.springframework.data.domain.PageRequest;


/**
 * 通用分页参数。
 *
 * <p>仅负责 Web 请求参数绑定，页码从 1 开始；转换为分页请求时委托
 * {@link PageParams} 完成每页上限与排序字段校验。</p>
 *
 * @author neopen
 * @see <a href="https://github.com/neopen/spring-boot-jpa-plus">GitHub 源码</a>
 * @see <a href="https://jpa.helpenx.com">官网</a>
 */
@ApiModel("分页参数")
public class PageParam extends BaseParam {
    /** 默认排序字段名。 */
    public static final String DEFAULT_SORT_FIELD = "id";
    /** 默认每页记录数。 */
    public static final int DEFAULT_ROW = 10;

    /** 页码，从 1 开始。 */
    @ApiModelProperty("第几页（默认1）")
    @Min(value = 0, message = "页数不能小于1")
    @Max(value = Integer.MAX_VALUE >> 12, message = "页数过大")
    private int start = 1;

    /** 每页记录数。 */
    @ApiModelProperty("每页大小（默认10）")
    @Min(value = 1, message = "每页大小过小")
    @Max(value = Integer.MAX_VALUE >> 2, message = "每页大小过大")
    private int limit = DEFAULT_ROW;

    /** 排序字段名。 */
    @ApiModelProperty("排序字段(如：需要根据name排序时，为该属性传入值name,默认ID)")
    @Size(max = 20, message = "排序字段过大")
    private String sort = DEFAULT_SORT_FIELD;

    /** 排序方向：0 表示降序，1 表示升序。 */
    @ApiModelProperty("排序顺序(倒序传值0, 顺序传值1, 默认倒序)")
    @Max(value = 1, message = "排序参数错误")
    @Min(value = 0, message = "排序参数错误")
    private int order = 0;

    /**
     * 获取页码。
     *
     * @return 从 1 开始的页码
     */
    public int getStart() {
        return start;
    }

    /**
     * 设置页码。
     *
     * @param start 从 1 开始的页码
     */
    public void setStart(int start) {
        this.start = start;
    }

    /**
     * 获取每页记录数。
     *
     * @return 每页记录数；原始值小于 5 时返回默认值
     */
    public int getLimit() {
        return limit < 5 ? DEFAULT_ROW : limit;
    }

    /**
     * 设置每页记录数。
     *
     * @param limit 每页记录数
     */
    public void setLimit(int limit) {
        this.limit = limit;
    }

    /**
     * 获取排序字段。
     *
     * @return 排序字段；未设置时返回默认字段
     */
    public String getSort() {
        return sort == null || sort.isBlank() ? DEFAULT_SORT_FIELD : sort;
    }

    /**
     * 设置排序字段。
     *
     * @param sort 排序字段名
     */
    public void setSort(String sort) {
        this.sort = sort;
    }

    /**
     * 获取排序方向参数。
     *
     * @return 0 表示降序，1 表示升序
     */
    public int getOrder() {
        return order;
    }

    /**
     * 设置排序方向参数。
     *
     * @param order 0 表示降序，1 表示升序
     */
    public void setOrder(int order) {
        this.order = order;
    }

    /**
     * 转换为核心分页参数，并校验排序字段。
     *
     * @param entityType 用于排序字段校验的实体类型
     * @return 核心分页参数
     * @throws IllegalArgumentException 分页参数非法、超过每页上限或排序字段非法时抛出
     */
    public PageParams toPageParams(Class<?> entityType) {
        return PageParams.builder()
                .page(Math.max(1, getStart()))
                .size(getLimit())
                .sort(getSort() + "," + (getOrder() > 0 ? "asc" : "desc"))
                .entityType(entityType)
                .build();
    }

    /**
     * 创建分页请求。
     *
     * @param entityType 用于排序字段校验的实体类型
     * @return 分页请求
     * @throws IllegalArgumentException 分页参数非法、超过每页上限或排序字段非法时抛出
     */
    public PageRequest pageRequest(Class<?> entityType) {
        return (PageRequest) toPageParams(entityType).toPageable();
    }

    /**
     * 创建不包含排序规则的分页请求。
     *
     * @return 未排序的分页请求
     * @throws IllegalArgumentException 分页参数非法或超过每页上限时抛出
     */
    public PageRequest defaultPage() {
        PageParams params = PageParams.builder()
                .page(Math.max(1, getStart()))
                .size(getLimit())
                .build();

        return PageRequest.of(params.getPage() - 1, params.getSize());
    }
}
