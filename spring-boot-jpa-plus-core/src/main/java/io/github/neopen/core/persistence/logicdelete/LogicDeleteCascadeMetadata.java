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

import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;

import java.lang.reflect.Field;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 逻辑删除级联元数据。
 *
 * <p>按实体类型扫描并缓存 {@link LogicDeleteCascade} 声明，
 * 解析出子实体类型与子实体指向父实体的关联字段名。</p>
 *
 * @author neopen
 * @since 0.9.0
 * @see <a href="https://github.com/neopen/spring-boot-jpa-plus">GitHub 源码</a>
 * @see <a href="https://jpa.helpenx.com">官网</a>
 */
final class LogicDeleteCascadeMetadata {

    /** 实体类型到级联声明的缓存。 */
    private static final Map<Class<?>, List<Target>> CACHE =
            new ConcurrentHashMap<>();

    /** 工具类不允许实例化。 */
    private LogicDeleteCascadeMetadata() {
    }

    /**
     * 查找实体及其父类上声明的级联目标。
     *
     * @param entityType 实体类型
     * @return 级联目标列表；未声明时返回空列表
     */
    static List<Target> find(Class<?> entityType) {
        return CACHE.computeIfAbsent(
                entityType,
                LogicDeleteCascadeMetadata::scan
        );
    }

    /**
     * 扫描实体及其父类上的级联字段。
     *
     * @param entityType 实体类型
     * @return 级联目标列表
     */
    private static List<Target> scan(Class<?> entityType) {
        List<Target> targets = new ArrayList<>();

        for (Class<?> current = entityType;
             current != null && current != Object.class;
             current = current.getSuperclass()) {
            for (Field field : current.getDeclaredFields()) {
                if (!field.isAnnotationPresent(LogicDeleteCascade.class)) {
                    continue;
                }

                targets.add(resolve(entityType, field));
            }
        }

        return List.copyOf(targets);
    }

    /**
     * 解析级联字段对应的子实体与关联字段。
     *
     * @param entityType 父实体类型
     * @param field      级联字段
     * @return 级联目标
     * @throws IllegalArgumentException 字段未声明支持的关联注解、
     *                                  缺少 {@code mappedBy}、无法解析子实体
     *                                  或子实体未标注 {@link LogicDelete} 时抛出
     */
    private static Target resolve(Class<?> entityType, Field field) {
        OneToMany oneToMany = field.getAnnotation(OneToMany.class);
        OneToOne oneToOne = field.getAnnotation(OneToOne.class);

        if (oneToMany == null && oneToOne == null) {
            throw new IllegalArgumentException(
                    "@LogicDeleteCascade requires @OneToMany or @OneToOne: "
                            + entityType.getName() + "#" + field.getName()
            );
        }

        String mappedBy = oneToMany != null
                ? oneToMany.mappedBy()
                : oneToOne.mappedBy();
        Class<?> declaredType = oneToMany != null
                ? oneToMany.targetEntity()
                : oneToOne.targetEntity();

        if (mappedBy == null || mappedBy.isBlank()) {
            throw new IllegalArgumentException(
                    "@LogicDeleteCascade requires mappedBy: "
                            + entityType.getName() + "#" + field.getName()
            );
        }

        Class<?> childType = resolveTarget(entityType, field, declaredType);

        if (!hasField(childType, mappedBy)) {
            throw new IllegalArgumentException(
                    "@LogicDeleteCascade mappedBy field not found: "
                            + childType.getName() + "#" + mappedBy
            );
        }

        if (LogicDeleteMetadata.find(childType).isEmpty()) {
            throw new IllegalArgumentException(
                    "@LogicDelete is required for cascade target: "
                            + childType.getName()
            );
        }

        return new Target(childType, mappedBy);
    }

    /**
     * 解析子实体类型。
     *
     * @param entityType   父实体类型
     * @param field        级联字段
     * @param declaredType 关联注解显式声明的目标类型
     * @return 子实体类型
     * @throws IllegalArgumentException 无法解析子实体类型时抛出
     */
    private static Class<?> resolveTarget(
            Class<?> entityType,
            Field field,
            Class<?> declaredType
    ) {
        if (declaredType != null && declaredType != void.class) {
            return declaredType;
        }

        if (!Collection.class.isAssignableFrom(field.getType())) {
            return field.getType();
        }

        Type genericType = field.getGenericType();

        if (genericType instanceof ParameterizedType parameterized) {
            Type[] arguments = parameterized.getActualTypeArguments();

            if (arguments.length == 1 && arguments[0] instanceof Class<?> type) {
                return type;
            }
        }

        throw new IllegalArgumentException(
                "@LogicDeleteCascade cannot resolve entity type: "
                        + entityType.getName() + "#" + field.getName()
        );
    }

    /**
     * 判断类型及其父类是否声明指定字段。
     *
     * @param entityType 实体类型
     * @param fieldName  字段名
     * @return 是否存在该字段
     */
    private static boolean hasField(Class<?> entityType, String fieldName) {
        for (Class<?> current = entityType;
             current != null && current != Object.class;
             current = current.getSuperclass()) {
            try {
                current.getDeclaredField(fieldName);
                return true;
            } catch (NoSuchFieldException ignored) {
                // 继续向父类查找
            }
        }

        return false;
    }

    /**
     * 级联目标。
     *
     * @param childType 子实体类型
     * @param mappedBy  子实体指向父实体的关联字段名
     */
    record Target(Class<?> childType, String mappedBy) {
    }
}
