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
package io.github.neopen.core.persistence.logicdelete;

import io.github.neopen.core.persistence.spec.SpecWrapper;
import io.github.neopen.core.scope.JpaPlusScope;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.OneToMany;
import jakarta.persistence.PersistenceUnitUtil;
import jakarta.persistence.Query;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.metamodel.EntityType;
import jakarta.persistence.metamodel.Metamodel;
import jakarta.persistence.metamodel.SingularAttribute;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.jpa.domain.Specification;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@link LogicDeletes} 单元测试。
 */
class LogicDeletesTest {

    /**
     * 恢复默认开关，避免测试间互相影响。
     */
    @AfterEach
    void reset() {
        LogicDeletes.setEnabled(true);
        LogicDeletes.clearScope("secondary");
        JpaPlusScope.clear();
    }

    /**
     * 验证标注了逻辑删除字段的实体被识别。
     */
    @Test
    void shouldDetectLogicDeleteField() {
        assertThat(LogicDeletes.isLogicDeleted(Order.class)).isTrue();
        assertThat(LogicDeletes.isLogicDeleted(Plain.class)).isFalse();
    }

    /**
     * 验证父类上的逻辑删除字段可以被识别。
     */
    @Test
    void shouldDetectInheritedLogicDeleteField() {
        assertThat(LogicDeletes.isLogicDeleted(InheritedChild.class)).isTrue();
    }

    /**
     * 验证非布尔类型的逻辑删除字段被拒绝。
     */
    @Test
    void shouldRejectNonBooleanLogicDeleteField() {
        assertThatThrownBy(
                () -> LogicDeletes.isLogicDeleted(Invalid.class)
        )
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("@LogicDelete field must be Boolean");
    }

    /**
     * 验证逻辑删除条件生成 {@code deleted = false}。
     */
    @Test
    void shouldBuildDeletedFalsePredicate() {
        Root<Order> root = mock(Root.class);
        CriteriaQuery<?> query = mock(CriteriaQuery.class);
        CriteriaBuilder cb = mock(CriteriaBuilder.class);
        Path<Object> deletedPath = mock(Path.class);
        Predicate expected = mock(Predicate.class);

        when(root.get("deleted")).thenReturn(deletedPath);
        when(cb.equal(deletedPath, false)).thenReturn(expected);

        Predicate predicate = LogicDeletes.filter(Order.class)
                .toPredicate(root, query, cb);

        assertThat(predicate).isSameAs(expected);
        verify(cb).equal(deletedPath, false);
    }

    /**
     * 验证按数据源作用域关闭过滤时不影响全局开关。
     */
    @Test
    void shouldUseScopedSwitch() {
        LogicDeletes.setEnabled("secondary", false);

        Root<Order> root = mock(Root.class);
        CriteriaQuery<?> query = mock(CriteriaQuery.class);
        CriteriaBuilder cb = mock(CriteriaBuilder.class);
        Predicate conjunction = mock(Predicate.class);

        when(cb.conjunction()).thenReturn(conjunction);

        Predicate scoped = JpaPlusScope.call(
                "secondary",
                () -> LogicDeletes.filter(Order.class)
                        .toPredicate(root, query, cb)
        );

        assertThat(scoped).isSameAs(conjunction);
        assertThat(LogicDeletes.isEnabled()).isTrue();
        assertThat(LogicDeletes.isEnabled("secondary")).isFalse();
        assertThat(LogicDeletes.isEnabled("unknown")).isTrue();
        verify(cb, never()).equal(any(Path.class), any(Object.class));
    }

    /**
     * 验证逻辑删除条件与业务条件按 AND 合并。
     */
    @Test
    void shouldCombineWithBusinessSpecification() {
        Root<Order> root = mock(Root.class);
        CriteriaQuery<?> query = mock(CriteriaQuery.class);
        CriteriaBuilder cb = mock(CriteriaBuilder.class);
        Path<Object> deletedPath = mock(Path.class);
        Predicate logicPredicate = mock(Predicate.class);
        Predicate businessPredicate = mock(Predicate.class);
        Predicate combined = mock(Predicate.class);

        when(root.get("deleted")).thenReturn(deletedPath);
        when(cb.equal(deletedPath, false)).thenReturn(logicPredicate);
        when(cb.and(logicPredicate, businessPredicate))
                .thenReturn(combined);

        Specification<Order> business =
                (r, q, c) -> businessPredicate;

        Predicate predicate = LogicDeletes
                .filter(Order.class, business)
                .toPredicate(root, query, cb);

        assertThat(predicate).isSameAs(combined);
        verify(cb).and(logicPredicate, businessPredicate);
    }

    /**
     * 验证未标注逻辑删除时原样返回业务条件。
     */
    @Test
    void shouldReturnOriginalSpecificationWhenNotAnnotated() {
        Specification<Plain> business = (r, q, c) -> mock(Predicate.class);

        assertThat(LogicDeletes.filter(Plain.class, business))
                .isSameAs(business);
    }

    /**
     * 验证 SpecWrapper 可以链式追加逻辑删除过滤。
     */
    @Test
    void shouldAppendLogicDeleteFilterThroughWrapper() {
        Root<Order> root = mock(Root.class);
        CriteriaQuery<?> query = mock(CriteriaQuery.class);
        CriteriaBuilder cb = mock(CriteriaBuilder.class);
        Path<Object> deletedPath = mock(Path.class);
        Path<Object> statusPath = mock(Path.class);
        Predicate logicPredicate = mock(Predicate.class);
        Predicate statusPredicate = mock(Predicate.class);
        Predicate combined = mock(Predicate.class);

        when(root.get("deleted")).thenReturn(deletedPath);
        when(root.get("status")).thenReturn(statusPath);
        when(cb.equal(deletedPath, false)).thenReturn(logicPredicate);
        when(cb.equal(statusPath, "PAID")).thenReturn(statusPredicate);
        when(cb.and(logicPredicate, statusPredicate))
                .thenReturn(combined);

        Predicate predicate = SpecWrapper.create(Order.class)
                .filterDeleted()
                .eq("status", "PAID")
                .toSpecification()
                .toPredicate(root, query, cb);

        assertThat(predicate).isSameAs(combined);
    }

    /**
     * 验证按主键逻辑删除生成更新语句。
     */
    @Test
    void shouldUpdateDeletedFlagById() {
        EntityManager entityManager = mockEntityManager();
        Query query = mockQuery(entityManager, 1);

        int affected = LogicDeletes.deleteById(
                entityManager,
                Order.class,
                5L
        );

        assertThat(affected).isEqualTo(1);
        verify(entityManager).createQuery(
                "update Order e set e.deleted = true where e.id in :ids"
        );
        verify(query).setParameter("ids", List.of(5L));
        verify(query).executeUpdate();
    }

    /**
     * 验证空主键集合不会执行语句。
     */
    @Test
    void shouldSkipEmptyIdCollection() {
        EntityManager entityManager = mockEntityManager();

        assertThat(LogicDeletes.deleteAllById(
                entityManager,
                Order.class,
                List.of()
        )).isZero();

        verify(entityManager, never()).createQuery(anyString());
    }

    /**
     * 验证实体标记为已删除。
     */
    @Test
    void shouldMarkEntitiesAsDeleted() {
        EntityManager entityManager = mockEntityManager();
        Order first = new Order();
        Order second = new Order();

        int count = LogicDeletes.deleteAll(
                entityManager,
                Order.class,
                List.of(first, second)
        );

        assertThat(count).isEqualTo(2);
        assertThat(first.isDeleted()).isTrue();
        assertThat(second.isDeleted()).isTrue();
    }

    /**
     * 验证未标注注解的实体拒绝逻辑删除。
     */
    @Test
    void shouldRejectLogicDeleteForAnnotatedOnly() {
        EntityManager entityManager = mockEntityManager();

        assertThatThrownBy(
                () -> LogicDeletes.deleteById(entityManager, Plain.class, 1L)
        )
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("@LogicDelete is required");
    }

    /**
     * 验证关闭逻辑删除过滤后返回恒成立条件。
     */
    @Test
    void shouldSkipFilterWhenDisabled() {
        LogicDeletes.setEnabled(false);

        Root<Order> root = mock(Root.class);
        CriteriaQuery<?> query = mock(CriteriaQuery.class);
        CriteriaBuilder cb = mock(CriteriaBuilder.class);
        Predicate conjunction = mock(Predicate.class);

        when(cb.conjunction()).thenReturn(conjunction);

        Predicate predicate = LogicDeletes.filter(Order.class)
                .toPredicate(root, query, cb);

        assertThat(predicate).isSameAs(conjunction);
        verify(root, never()).get("deleted");
    }

    /**
     * 验证关闭过滤后业务条件原样返回。
     */
    @Test
    void shouldReturnBusinessSpecificationWhenDisabled() {
        LogicDeletes.setEnabled(false);

        Specification<Order> business = (r, q, c) -> mock(Predicate.class);

        assertThat(LogicDeletes.filter(Order.class, business))
                .isSameAs(business);
        assertThat(LogicDeletes.isEnabled()).isFalse();
    }

    /**
     * 验证按主键恢复生成取消删除标记的更新语句。
     */
    @Test
    void shouldRestoreById() {
        EntityManager entityManager = mockEntityManager();
        Query query = mockQuery(entityManager, 1);

        int affected = LogicDeletes.restoreById(
                entityManager,
                Order.class,
                5L
        );

        assertThat(affected).isEqualTo(1);
        verify(entityManager).createQuery(
                "update Order e set e.deleted = false where e.id in :ids"
        );
        verify(query).setParameter("ids", List.of(5L));
        verify(query).executeUpdate();
    }

    /**
     * 验证批量恢复空主键集合不会执行语句。
     */
    @Test
    void shouldSkipRestoreForEmptyIds() {
        EntityManager entityManager = mockEntityManager();

        assertThat(LogicDeletes.restoreAllById(
                entityManager,
                Order.class,
                List.of()
        )).isZero();

        verify(entityManager, never()).createQuery(anyString());
    }

    /**
     * 验证实体恢复后删除标记被取消。
     */
    @Test
    void shouldClearDeletedFlag() {
        EntityManager entityManager = mockEntityManager();
        Order first = new Order();
        Order second = new Order();

        LogicDeletes.deleteAll(entityManager, Order.class, List.of(first, second));

        int count = LogicDeletes.restoreAll(
                entityManager,
                Order.class,
                List.of(first, second)
        );

        assertThat(count).isEqualTo(2);
        assertThat(first.isDeleted()).isFalse();
        assertThat(second.isDeleted()).isFalse();
    }

    /**
     * 验证按主键删除时会级联标记子实体。
     */
    @Test
    void shouldCascadeDeleteChildren() {
        Query updateParent = mockUpdateQuery(1);
        Query selectChildren = mockSelectQuery(List.of(10L, 11L));
        Query updateChildren = mockUpdateQuery(2);
        EntityManager entityManager = mockCascadeEntityManager(
                Map.of(
                        "update SingleParent e set e.deleted = true"
                                + " where e.id in :ids",
                        updateParent,
                        "select c.id from SingleChild c"
                                + " where c.parent.id in :ids and c.deleted = false",
                        selectChildren,
                        "update SingleChild e set e.deleted = true"
                                + " where e.id in :ids",
                        updateChildren
                ),
                SingleParent.class,
                SingleChild.class
        );

        int affected = LogicDeletes.deleteById(
                entityManager,
                SingleParent.class,
                1L
        );

        assertThat(affected).isEqualTo(1);
        verify(updateParent).setParameter("ids", List.of(1L));
        verify(updateParent).executeUpdate();
        verify(selectChildren).setParameter("ids", Set.of(1L));
        verify(updateChildren).setParameter("ids", Set.of(10L, 11L));
        verify(updateChildren).executeUpdate();
    }

    /**
     * 验证级联删除会沿多级关联向下递归。
     */
    @Test
    void shouldCascadeDeleteMultiLevel() {
        Query updateParent = mockUpdateQuery(1);
        Query selectChildren = mockSelectQuery(List.of(10L));
        Query updateChildren = mockUpdateQuery(1);
        Query selectGrandChildren = mockSelectQuery(List.of(100L));
        Query updateGrandChildren = mockUpdateQuery(1);
        EntityManager entityManager = mockCascadeEntityManager(
                Map.of(
                        "update CascadeParent e set e.deleted = true"
                                + " where e.id in :ids",
                        updateParent,
                        "select c.id from CascadeChild c"
                                + " where c.parent.id in :ids and c.deleted = false",
                        selectChildren,
                        "update CascadeChild e set e.deleted = true"
                                + " where e.id in :ids",
                        updateChildren,
                        "select c.id from CascadeGrandChild c"
                                + " where c.child.id in :ids and c.deleted = false",
                        selectGrandChildren,
                        "update CascadeGrandChild e set e.deleted = true"
                                + " where e.id in :ids",
                        updateGrandChildren
                ),
                CascadeParent.class,
                CascadeChild.class,
                CascadeGrandChild.class
        );

        LogicDeletes.deleteById(entityManager, CascadeParent.class, 1L);

        verify(selectGrandChildren).setParameter("ids", Set.of(10L));
        verify(updateGrandChildren).setParameter("ids", Set.of(100L));
        verify(updateGrandChildren).executeUpdate();
    }

    /**
     * 验证循环引用不会导致无限递归或重复更新。
     */
    @Test
    void shouldStopCascadeOnCycle() {
        Query updateA = mockUpdateQuery(1);
        Query selectB = mockSelectQuery(List.of(2L));
        Query updateB = mockUpdateQuery(1);
        Query selectA = mockSelectQuery(List.of(1L));
        EntityManager entityManager = mockCascadeEntityManager(
                Map.of(
                        "update CycleA e set e.deleted = true"
                                + " where e.id in :ids",
                        updateA,
                        "select c.id from CycleB c"
                                + " where c.a.id in :ids and c.deleted = false",
                        selectB,
                        "update CycleB e set e.deleted = true"
                                + " where e.id in :ids",
                        updateB,
                        "select c.id from CycleA c"
                                + " where c.b.id in :ids and c.deleted = false",
                        selectA
                ),
                CycleA.class,
                CycleB.class
        );

        LogicDeletes.deleteById(entityManager, CycleA.class, 1L);

        verify(updateA, times(1)).executeUpdate();
        verify(updateB, times(1)).executeUpdate();
        verify(selectA).getResultList();
    }

    /**
     * 验证按实体删除时会通过主键触发级联。
     */
    @Test
    void shouldCascadeWhenDeletingEntities() {
        Query updateChildren = mockUpdateQuery(1);
        Query selectChildren = mockSelectQuery(List.of(10L));
        EntityManager entityManager = mockCascadeEntityManager(
                Map.of(
                        "select c.id from SingleChild c"
                                + " where c.parent.id in :ids and c.deleted = false",
                        selectChildren,
                        "update SingleChild e set e.deleted = true"
                                + " where e.id in :ids",
                        updateChildren
                ),
                SingleParent.class,
                SingleChild.class
        );
        EntityManagerFactory factory = mock(EntityManagerFactory.class);
        PersistenceUnitUtil unitUtil = mock(PersistenceUnitUtil.class);
        SingleParent parent = new SingleParent();
        parent.id = 1L;

        when(entityManager.getEntityManagerFactory()).thenReturn(factory);
        when(factory.getPersistenceUnitUtil()).thenReturn(unitUtil);
        when(unitUtil.getIdentifier(parent)).thenReturn(1L);

        int count = LogicDeletes.deleteAll(
                entityManager,
                SingleParent.class,
                List.of(parent)
        );

        assertThat(count).isEqualTo(1);
        assertThat(parent.deleted).isTrue();
        verify(selectChildren).setParameter("ids", Set.of(1L));
        verify(updateChildren).setParameter("ids", Set.of(10L));
        verify(updateChildren).executeUpdate();
    }

    /**
     * 验证子实体未标注逻辑删除注解时级联失败。
     */
    @Test
    void shouldRejectCascadeChildWithoutLogicDelete() {
        Query updateParent = mockUpdateQuery(1);
        Query selectChildren = mockSelectQuery(List.of(10L));
        EntityManager entityManager = mockCascadeEntityManager(
                Map.of(
                        "update PlainParent e set e.deleted = true"
                                + " where e.id in :ids",
                        updateParent,
                        "select c.id from PlainChild c"
                                + " where c.parent.id in :ids and c.deleted = false",
                        selectChildren
                ),
                PlainParent.class,
                PlainChild.class
        );

        assertThatThrownBy(
                () -> LogicDeletes.deleteById(
                        entityManager,
                        PlainParent.class,
                        1L
                )
        )
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("@LogicDelete is required");
    }

    /**
     * 验证级联注解缺少关联映射时快速失败。
     */
    @Test
    void shouldRejectCascadeWithoutAssociation() {
        assertThatThrownBy(
                () -> LogicDeleteCascadeMetadata.find(InvalidCascade.class)
        )
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining(
                        "@LogicDeleteCascade requires @OneToMany or @OneToOne"
                );
    }

    /**
     * 验证级联注解缺少 mappedBy 时快速失败。
     */
    @Test
    void shouldRejectCascadeWithoutMappedBy() {
        assertThatThrownBy(
                () -> LogicDeleteCascadeMetadata.find(
                        MissingMappedByCascade.class
                )
        )
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining(
                        "@LogicDeleteCascade requires mappedBy"
                );
    }

    /**
     * 验证级联关联字段找不到子实体字段时快速失败。
     */
    @Test
    void shouldRejectCascadeWithUnknownMappedByField() {
        assertThatThrownBy(
                () -> LogicDeleteCascadeMetadata.find(
                        UnknownMappedByCascade.class
                )
        )
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining(
                        "@LogicDeleteCascade mappedBy field not found"
                );
    }

    /**
     * 验证无法解析子实体泛型时快速失败。
     */
    @Test
    void shouldRejectCascadeWithRawCollection() {
        assertThatThrownBy(
                () -> LogicDeleteCascadeMetadata.find(RawCollectionCascade.class)
        )
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining(
                        "@LogicDeleteCascade cannot resolve entity type"
                );
    }

    /**
     * 创建支持多实体元数据与按语句分派查询的模拟实体管理器。
     *
     * @param queries      JPQL 到模拟查询对象的映射
     * @param entityTypes  参与测试的实体类型
     * @return 实体管理器
     */
    private EntityManager mockCascadeEntityManager(
            Map<String, Query> queries,
            Class<?>... entityTypes
    ) {
        EntityManager entityManager = mock(EntityManager.class);
        Metamodel metamodel = mock(Metamodel.class);

        when(entityManager.getMetamodel()).thenReturn(metamodel);
        when(entityManager.createQuery(anyString())).thenAnswer(
                invocation -> queries.get(invocation.getArgument(0))
        );

        Map<Class<?>, EntityType<?>> types = new HashMap<>();

        for (Class<?> entityType : entityTypes) {
            EntityType<?> type = mock(EntityType.class);
            SingularAttribute<?, ?> id = mock(SingularAttribute.class);

            when(id.isId()).thenReturn(true);
            when(id.getName()).thenReturn("id");
            when(type.getName()).thenReturn(entityType.getSimpleName());
            doReturn(Set.of(id)).when(type).getSingularAttributes();
            types.put(entityType, type);
        }

        doAnswer(invocation -> types.get(invocation.getArgument(0)))
                .when(metamodel)
                .entity(any(Class.class));

        return entityManager;
    }

    /**
     * 模拟更新语句。
     *
     * @param affected 受影响行数
     * @return 查询对象
     */
    private Query mockUpdateQuery(int affected) {
        Query query = mock(Query.class);

        when(query.executeUpdate()).thenReturn(affected);

        return query;
    }

    /**
     * 模拟查询语句。
     *
     * @param ids 查询返回的主键
     * @return 查询对象
     */
    private Query mockSelectQuery(List<?> ids) {
        Query query = mock(Query.class);

        when(query.getResultList()).thenReturn(new java.util.ArrayList<>(ids));

        return query;
    }

    /**
     * 创建带实体元数据的模拟实体管理器。
     *
     * @return 实体管理器
     */
    private EntityManager mockEntityManager() {
        EntityManager entityManager = mock(EntityManager.class);
        Metamodel metamodel = mock(Metamodel.class);
        EntityType<Order> entityType = mock(EntityType.class);
        SingularAttribute<? super Order, ?> id =
                mock(SingularAttribute.class);

        when(entityManager.getMetamodel()).thenReturn(metamodel);
        doReturn(entityType).when(metamodel).entity(Order.class);
        when(entityType.getName()).thenReturn("Order");
        when(entityType.getSingularAttributes()).thenReturn(Set.of(id));
        when(id.isId()).thenReturn(true);
        when(id.getName()).thenReturn("id");

        return entityManager;
    }

    /**
     * 模拟更新语句。
     *
     * @param entityManager 实体管理器
     * @param affected      受影响行数
     * @return 查询对象
     */
    private Query mockQuery(EntityManager entityManager, int affected) {
        Query query = mock(Query.class);

        when(entityManager.createQuery(anyString())).thenReturn(query);
        when(query.executeUpdate()).thenReturn(affected);

        return query;
    }

    /** 带逻辑删除字段的实体。 */
    private static class Order {

        /** 主键。 */
        private Long id;

        /** 状态。 */
        private String status;

        /** 是否已删除。 */
        @LogicDelete
        private Boolean deleted;

        /**
         * 判断是否已标记删除。
         *
         * @return 是否已删除
         */
        boolean isDeleted() {
            return Boolean.TRUE.equals(deleted);
        }
    }

    /** 不带逻辑删除字段的实体。 */
    private static class Plain {

        /** 主键。 */
        private Long id;
    }

    /** 逻辑删除字段定义在父类的实体。 */
    private static class InheritedChild extends InheritedParent {
    }

    /** 逻辑删除字段定义在父类。 */
    private static class InheritedParent {

        /** 是否已删除。 */
        @LogicDelete
        private boolean deleted;
    }

    /** 逻辑删除字段类型非法的实体。 */
    private static class Invalid {

        /** 是否已删除。 */
        @LogicDelete
        private String deleted;
    }

    /** 单层级联父实体。 */
    private static class SingleParent {

        /** 主键。 */
        private Long id;

        /** 是否已删除。 */
        @LogicDelete
        private Boolean deleted;

        /** 子实体列表。 */
        @OneToMany(mappedBy = "parent")
        @LogicDeleteCascade
        private List<SingleChild> children;
    }

    /** 单层级联子实体。 */
    private static class SingleChild {

        /** 父实体。 */
        private SingleParent parent;

        /** 是否已删除。 */
        @LogicDelete
        private Boolean deleted;
    }

    /** 级联删除父实体。 */
    private static class CascadeParent {

        /** 主键。 */
        private Long id;

        /** 是否已删除。 */
        @LogicDelete
        private Boolean deleted;

        /** 子实体列表。 */
        @OneToMany(mappedBy = "parent")
        @LogicDeleteCascade
        private List<CascadeChild> children;
    }

    /** 级联删除子实体。 */
    private static class CascadeChild {

        /** 主键。 */
        private Long id;

        /** 父实体。 */
        private CascadeParent parent;

        /** 是否已删除。 */
        @LogicDelete
        private Boolean deleted;

        /** 孙实体列表。 */
        @OneToMany(mappedBy = "child")
        @LogicDeleteCascade
        private List<CascadeGrandChild> grandChildren;
    }

    /** 级联删除孙实体。 */
    private static class CascadeGrandChild {

        /** 主键。 */
        private Long id;

        /** 父实体。 */
        private CascadeChild child;

        /** 是否已删除。 */
        @LogicDelete
        private Boolean deleted;
    }

    /** 循环引用实体 A。 */
    private static class CycleA {

        /** 主键。 */
        private Long id;

        /** 是否已删除。 */
        @LogicDelete
        private Boolean deleted;

        /** 关联的 B 列表。 */
        @OneToMany(mappedBy = "a")
        @LogicDeleteCascade
        private List<CycleB> bs;

        /** 反向关联字段。 */
        private CycleB b;
    }

    /** 循环引用实体 B。 */
    private static class CycleB {

        /** 主键。 */
        private Long id;

        /** 关联的 A。 */
        private CycleA a;

        /** 是否已删除。 */
        @LogicDelete
        private Boolean deleted;

        /** 关联的 A 列表。 */
        @OneToMany(mappedBy = "b")
        @LogicDeleteCascade
        private List<CycleA> as;
    }

    /** 父实体声明级联但子实体缺少逻辑删除字段。 */
    private static class PlainParent {

        /** 主键。 */
        private Long id;

        /** 是否已删除。 */
        @LogicDelete
        private Boolean deleted;

        /** 子实体列表。 */
        @OneToMany(mappedBy = "parent")
        @LogicDeleteCascade
        private List<PlainChild> children;
    }

    /** 未标注逻辑删除的子实体。 */
    private static class PlainChild {

        /** 父实体。 */
        private PlainParent parent;
    }

    /** 级联注解未放在关联字段上。 */
    private static class InvalidCascade {

        /** 错误标注的字段。 */
        @LogicDeleteCascade
        private List<CascadeChild> children;
    }

    /** 级联关联缺少 mappedBy。 */
    private static class MissingMappedByCascade {

        /** 关联字段。 */
        @OneToMany
        @LogicDeleteCascade
        private List<CascadeChild> children;
    }

    /** 级联关联的 mappedBy 指向不存在的字段。 */
    private static class UnknownMappedByCascade {

        /** 关联字段。 */
        @OneToMany(mappedBy = "missing")
        @LogicDeleteCascade
        private List<CascadeChild> children;
    }

    /** 级联关联使用原始集合类型。 */
    private static class RawCollectionCascade {

        /** 关联字段。 */
        @SuppressWarnings("rawtypes")
        @OneToMany(mappedBy = "parent")
        @LogicDeleteCascade
        private List children;
    }
}
