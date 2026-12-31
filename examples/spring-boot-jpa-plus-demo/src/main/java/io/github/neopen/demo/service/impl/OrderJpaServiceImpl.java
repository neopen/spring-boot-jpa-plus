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
package io.github.neopen.demo.service.impl;

import io.github.neopen.demo.bean.entity.Order;
import io.github.neopen.demo.bean.entity.OrderProduct;
import io.github.neopen.demo.bean.param.OrderQueryParam;
import io.github.neopen.demo.bean.vo.OrderVo;
import io.github.neopen.demo.persistence.repo.OrderRepo;
import io.github.neopen.demo.service.OrderProductService;
import io.github.neopen.demo.service.support.AbstractOrderService;
import io.github.neopen.core.persistence.sort.Sorts;
import io.github.neopen.core.persistence.spec.SpecWrapper;
import io.github.neopen.extension.response.JsonResult;
import io.github.neopen.extension.response.JsonPageConverter;
import jakarta.persistence.criteria.*;
import org.springframework.context.annotation.Primary;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 基于 Spring Data JPA 的订单服务实现。
 *
 * <p>使用 {@code Specification} 动态拼接查询条件，通过仓库完成分页和列表查询。
 * 除基础字段过滤外，还演示订单项连表查询、去重和金额区间过滤。</p>
 *
 * @author neopen
 * @see <a href="https://github.com/neopen/spring-boot-jpa-plus">GitHub 源码</a>
 * @see <a href="https://jpa.helpenx.com">官网</a>
 */
@Service("orderJpaService")
@Primary
public class OrderJpaServiceImpl extends AbstractOrderService {

    /**
     * 创建 JPA 订单服务。
     *
     * @param orderRepo           订单数据仓库
     * @param orderProductService 订单项业务服务
     * @param jsonPageConverter   分页响应转换器
     */
    public OrderJpaServiceImpl(
            OrderRepo orderRepo,
            OrderProductService orderProductService,
            JsonPageConverter jsonPageConverter
    ) {
        super(orderRepo, orderProductService, jsonPageConverter);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<Predicate> buildPredicates(
            Root<Order> root,
            CriteriaQuery<?> query,
            CriteriaBuilder cb,
            OrderQueryParam param
    ) {
        if (param == null) {
            return List.of();
        }

        SpecWrapper<Order> wrapper = SpecWrapper.create(Order.class)
                .filterDeleted()
                .apply(param);

        // 订单项条件存在时才建立连表，避免无谓的 join 和重复行。
        if (hasText(param.getProductName()) || param.getMinQuantity() != null) {
            wrapper.join("orderProducts");

            if (hasText(param.getProductName())) {
                wrapper.like("orderProducts.productName", param.getProductName());
            }

            if (param.getMinQuantity() != null) {
                wrapper.ge("orderProducts.quantity", param.getMinQuantity());
            }
        }

        return List.of(wrapper.toPredicate(root, query, cb));
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public JsonResult<List<OrderVo>> getPage(OrderQueryParam param) throws Exception {
        Sort sort = Sorts.parse(
                param.getSort() + "," + (param.getOrder() > 0 ? "asc" : "desc"),
                Order.class
        );

        Page<Order> orderPage = orderRepo.findAll(
                getSpecExecutor(param),
                param.pageRequest(sort)
        );

        return jsonPageConverter.convert(
                parseVoList(orderPage.getContent()),
                orderPage.getTotalElements()
        );
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public JsonResult<List<OrderVo>> getList(OrderQueryParam param) throws Exception {
        return jsonPageConverter.convert(
                parseVoList(orderRepo.findAll(getSpecExecutor(param)))
        );
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public OrderVo getDetail(String orderNo) throws Exception {
        Order order = orderRepo.findByOrderNo(orderNo)
                .orElseThrow(() -> new IllegalArgumentException("订单不存在"));

        OrderVo vo = parseVo(order);
        vo.setOrderProducts(orderProductService.getOrderProductsByOrder(order));

        return vo;
    }

    /**
     * 判断字符串是否包含有效文本。
     *
     * @param value 待判断字符串
     * @return 非空白时返回 {@code true}
     */
    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
