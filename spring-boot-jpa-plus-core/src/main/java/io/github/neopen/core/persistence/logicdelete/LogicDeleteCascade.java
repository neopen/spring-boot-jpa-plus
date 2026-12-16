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

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 逻辑删除级联标记注解。
 *
 * <p>标注在父实体的关联字段上，要求该字段同时声明
 * {@code @OneToMany(mappedBy = ...)} 或 {@code @OneToOne(mappedBy = ...)}：
 * 子实体持有指向父实体的外键。父实体逻辑删除时，所有通过该关联
 * 指向父实体的子记录会被同步标记为已删除，并沿子实体的级联声明
 * 继续向下传播。</p>
 *
 * <pre>{@code
 * @Entity
 * public class Order {
 *
 *     @Id
 *     private Long id;
 *
 *     @LogicDelete
 *     private Boolean deleted = Boolean.FALSE;
 *
 *     @OneToMany(mappedBy = "order")
 *     @LogicDeleteCascade
 *     private List<OrderItem> items;
 * }
 *
 * @Entity
 * public class OrderItem {
 *
 *     @Id
 *     private Long id;
 *
 *     @ManyToOne
 *     private Order order;
 *
 *     @LogicDelete
 *     private Boolean deleted = Boolean.FALSE;
 * }
 * }</pre>
 *
 * <p>级联只作用于 {@link LogicDeletes} 的写侧删除方法：</p>
 * <ul>
 *     <li>通过 {@code mappedBy} 定位子实体指向父实体的关联字段，
 *     通过泛型参数或注解的 {@code targetEntity} 定位子实体类型；</li>
 *     <li>使用实体管理器直接执行 JPQL 更新，不触发实体生命周期回调，
 *     不追加租户与数据权限条件；</li>
 *     <li>多级关联按层递归，循环引用通过已访问集合去重；</li>
 *     <li>恢复操作不会自动恢复级联删除的子记录；物理删除
 *     （如 {@code JpaRepository#deleteById}）不受该注解影响。</li>
 * </ul>
 *
 * @author neopen
 * @since 0.9.0
 * @see LogicDeletes
 * @see <a href="https://github.com/neopen/spring-boot-jpa-plus">GitHub 源码</a>
 * @see <a href="https://jpa.helpenx.com">官网</a>
 */
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface LogicDeleteCascade {
}
