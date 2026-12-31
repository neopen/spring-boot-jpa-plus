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
package io.github.neopen.demo.integration;

import io.github.neopen.core.persistence.condition.ConditionOperator;
import io.github.neopen.core.persistence.condition.QueryCondition;
import io.github.neopen.core.persistence.spec.JpaPlusSpecExecutor;
import io.github.neopen.core.persistence.spec.SpecWrapper;
import io.github.neopen.demo.bean.entity.Order;
import io.github.neopen.demo.bean.param.OrderParam;
import io.github.neopen.demo.bean.param.OrderQueryParam;
import io.github.neopen.demo.bean.vo.OrderSummaryVo;
import io.github.neopen.demo.bean.vo.OrderVo;
import io.github.neopen.demo.persistence.repo.OrderRepo;
import io.github.neopen.demo.service.OrderService;
import io.github.neopen.demo.service.QueryFeatureService;
import io.github.neopen.core.persistence.manager.JpaPlusHqlExecutor;
import io.github.neopen.core.persistence.manager.JpaPlusSqlExecutor;
import io.github.neopen.demo.support.TestDataFactory;
import io.github.neopen.extension.response.JsonResult;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Slice;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 查询能力集成测试。
 *
 * <p>覆盖逻辑删除过滤、Specification 查询执行器、条件分组与嵌套
 * 参数对象。</p>
 */
@Tag("integration")
@SpringBootTest
@Transactional
class QueryCapabilityIntegrationTest {

    /** 订单服务。 */
    @Autowired
    @Qualifier("orderJpaService")
    private OrderService orderService;

    /** 订单仓库。 */
    @Autowired
    private OrderRepo orderRepo;

    /** 实体管理器。 */
    @Autowired
    private EntityManager entityManager;

    /** 查询能力示例服务。 */
    @Autowired
    private QueryFeatureService queryFeatureService;

    /** HQL 执行器。 */
    @Autowired
    private JpaPlusHqlExecutor hqlExecutor;

    /** 原生 SQL 执行器。 */
    @Autowired
    private JpaPlusSqlExecutor sqlExecutor;

    /**
     * 验证流式查询按主键升序返回未删除订单。
     *
     * @throws Exception 新增订单失败时抛出
     */
    @Test
    void shouldStreamOrders() throws Exception {
        orderService.add(TestDataFactory.orderParam("ST-001", "PAID"));
        orderService.add(TestDataFactory.orderParam("ST-002", "PAID"));
        entityManager.clear();

        assertThat(queryFeatureService.streamSummaries("ST-"))
                .extracting(OrderSummaryVo::getOrderNo)
                .containsExactly("ST-001", "ST-002");
    }

    /**
     * 验证 JPA 查询自动排除逻辑删除的订单。
     *
     * @throws Exception 新增订单失败时抛出
     */
    @Test
    void shouldExcludeLogicallyDeletedOrders() throws Exception {
        orderService.add(TestDataFactory.orderParam("LD-001", "PAID"));
        orderService.add(TestDataFactory.orderParam("LD-002", "PAID"));

        Order deleted = orderRepo.findByOrderNo("LD-001")
                .orElseThrow();
        deleted.setDeleted(Boolean.TRUE);
        orderRepo.saveAndFlush(deleted);
        entityManager.clear();

        OrderQueryParam param = new OrderQueryParam();
        param.setOrderNo("LD-");

        JsonResult<List<OrderVo>> result = orderService.getPage(param);

        assertThat(result.getCount()).isEqualTo(1);
        assertThat(result.getData())
                .extracting(OrderVo::getOrderNo)
                .containsExactly("LD-002");
    }

    /**
     * 验证查询执行器的分页与切片。
     *
     * @throws Exception 新增订单失败时抛出
     */
    @Test
    void shouldPageAndSliceWithSpecExecutor() throws Exception {
        orderService.add(TestDataFactory.orderParam("EX-001", "PAID"));
        orderService.add(TestDataFactory.orderParam("EX-002", "PAID"));
        orderService.add(TestDataFactory.orderParam("EX-003", "PAID"));

        JpaPlusSpecExecutor<Order> executor =
                JpaPlusSpecExecutor.of(entityManager, Order.class, "id");
        Specification<Order> specification = SpecWrapper
                .create(Order.class)
                .like("orderNo", "EX-")
                .toSpecification();

        Page<Order> page = executor.findPage(
                specification,
                PageRequest.of(1, 2, Sort.by("orderNo"))
        );

        assertThat(page.getTotalElements()).isEqualTo(3);
        assertThat(page.getContent())
                .extracting(Order::getOrderNo)
                .containsExactly("EX-003");

        Slice<Order> slice = executor.findSlice(
                specification,
                PageRequest.of(0, 2, Sort.by("orderNo"))
        );

        assertThat(slice.getContent())
                .extracting(Order::getOrderNo)
                .containsExactly("EX-001", "EX-002");
        assertThat(slice.hasNext()).isTrue();

        try (Stream<Order> stream = executor.stream(specification)) {
            assertThat(stream.map(Order::getOrderNo).toList())
                    .containsExactly("EX-001", "EX-002", "EX-003");
        }
    }

    /**
     * 验证同组条件按 OR 组合、分组之间按 AND 组合。
     *
     * @throws Exception 新增订单失败时抛出
     */
    @Test
    void shouldApplyGroupedConditionsAsOrBranch() throws Exception {
        orderService.add(TestDataFactory.orderParam("GP-001", "PAID"));

        OrderParam special = TestDataFactory.orderParam("GP-002", "PAID");
        special.setReceiverName("特殊收货人");
        orderService.add(special);

        OrderParam cancelled = TestDataFactory.orderParam("GP-003", "CANCELLED");
        cancelled.setReceiverName("特殊收货人");
        orderService.add(cancelled);

        GroupOrderParam param = new GroupOrderParam();
        param.status = "PAID";
        param.orderNo = "GP-001";
        param.receiverName = "特殊";

        List<Order> orders = orderRepo.findAll(
                SpecWrapper.create(Order.class)
                        .apply(param)
                        .toSpecification()
        );

        assertThat(orders)
                .extracting(Order::getOrderNo)
                .containsExactlyInAnyOrder("GP-001", "GP-002");
    }

    /**
     * 验证嵌套参数对象中的条件被识别。
     *
     * @throws Exception 新增订单失败时抛出
     */
    @Test
    void shouldApplyNestedParamConditions() throws Exception {
        orderService.add(TestDataFactory.orderParam("NP-001", "PAID"));
        orderService.add(TestDataFactory.orderParam("NP-002", "PAID"));
        orderService.add(TestDataFactory.orderParam("NP-003", "CANCELLED"));

        NestedOrderParam param = new NestedOrderParam();
        param.status = "PAID";
        param.keyword = new KeywordPart();
        param.keyword.orderNo = "NP-00";

        List<Order> orders = orderRepo.findAll(
                SpecWrapper.create(Order.class)
                        .apply(param)
                        .toSpecification()
        );

        assertThat(orders)
                .extracting(Order::getOrderNo)
                .containsExactlyInAnyOrder("NP-001", "NP-002");
    }

    /**
     * 验证 HQL 流查询绑定命名参数并返回真实结果。
     *
     * @throws Exception 新增订单失败时抛出
     */
    @Test
    void shouldStreamHqlResults() throws Exception {
        orderService.add(TestDataFactory.orderParam("HS-001", "PAID"));
        orderService.add(TestDataFactory.orderParam("HS-002", "PAID"));
        orderService.add(TestDataFactory.orderParam("HS-003", "CANCELLED"));
        entityManager.flush();
        entityManager.clear();

        try (Stream<String> stream = hqlExecutor.stream(
                "select o.orderNo from Order o "
                        + "where o.orderNo like :prefix and o.status = :status "
                        + "order by o.orderNo",
                Map.of("prefix", "HS-%", "status", "PAID"),
                String.class
        )) {
            assertThat(stream.toList()).containsExactly("HS-001", "HS-002");
        }
    }

    /**
     * 验证原生 SQL 流查询与实体映射。
     *
     * @throws Exception 新增订单失败时抛出
     */
    @Test
    void shouldStreamSqlResults() throws Exception {
        orderService.add(TestDataFactory.orderParam("SS-001", "PAID"));
        orderService.add(TestDataFactory.orderParam("SS-002", "PAID"));
        entityManager.flush();
        entityManager.clear();

        try (Stream<Order> stream = sqlExecutor.stream(
                "select * from t_order where order_no like :prefix "
                        + "order by order_no",
                Map.of("prefix", "SS-%"),
                Order.class
        )) {
            assertThat(stream.toList())
                    .extracting(Order::getOrderNo)
                    .containsExactly("SS-001", "SS-002");
        }
    }

    /** 带条件分组的订单查询参数。 */
    private static class GroupOrderParam {

        /** 订单状态。 */
        @QueryCondition
        private String status;

        /** 订单编号，与收货人同组。 */
        @QueryCondition(
                group = "keyword",
                operator = ConditionOperator.LIKE
        )
        private String orderNo;

        /** 收货人，与订单编号同组。 */
        @QueryCondition(
                group = "keyword",
                operator = ConditionOperator.LIKE
        )
        private String receiverName;
    }

    /** 嵌套订单查询参数。 */
    private static class NestedOrderParam {

        /** 订单状态。 */
        @QueryCondition
        private String status;

        /** 关键字条件。 */
        private KeywordPart keyword;
    }

    /** 关键字条件。 */
    private static class KeywordPart {

        /** 订单编号。 */
        @QueryCondition(operator = ConditionOperator.LIKE)
        private String orderNo;
    }
}
