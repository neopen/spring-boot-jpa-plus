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
package io.github.neopen.core.persistence.sql;

import io.github.neopen.core.persistence.condition.ConditionOperator;
import io.github.neopen.core.persistence.condition.QueryCondition;
import io.github.neopen.core.persistence.condition.QueryConditionEntry;
import io.github.neopen.core.persistence.condition.QueryConditionMapper;
import org.springframework.data.domain.Sort;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.regex.Pattern;

/**
 * 原生 SQL 查询构造器。
 *
 * <p>面向单表查询，通过链式调用构造 select、where、group by、order by，
 * 条件默认按 AND 组合，可通过 {@link #and(Consumer)} 和
 * {@link #or(Consumer)} 构建嵌套条件分组。</p>
 *
 * <p>等值、比较、模糊、集合和区间等条件的列名默认自动补全表别名；
 * {@code count(*)}、函数表达式等非简单列名保持原样。select 列始终
 * 按传入内容原样使用。</p>
 *
 * @author neopen
 * @since 0.1.1
 * @see <a href="https://github.com/neopen/spring-boot-jpa-plus">GitHub 源码</a>
 * @see <a href="https://jpa.helpenx.com">官网</a>
 */
public final class SqlWrapper {

    /** 默认表别名。 */
    private static final String DEFAULT_ALIAS = "o";

    /** 可用于自动补全别名的简单列名。 */
    private static final String SIMPLE_COLUMN = "[A-Za-z_][A-Za-z0-9_$]*";

    /** count 子查询别名。 */
    private static final String COUNT_ALIAS = "jpa_plus_count";

    /** 查询表名。 */
    private final String table;

    /** 表别名。 */
    private final String alias;

    /** select 列。 */
    private final List<String> selectColumns = new ArrayList<>();

    /** 条件节点。 */
    private final List<Node> nodes = new ArrayList<>();

    /** 分组列。 */
    private final List<String> groupByColumns = new ArrayList<>();

    /** having 条件片段；未设置时为 {@code null}。 */
    private String having;

    /** union 子查询。 */
    private final List<UnionPart> unions = new ArrayList<>();

    /** 排序项。 */
    private final List<OrderItem> orders = new ArrayList<>();

    /** 查询参数字段到数据库列名的映射。 */
    private final Map<String, String> aliases = new LinkedHashMap<>();

    /**
     * 创建查询构造器。
     *
     * @param table 表名
     * @param alias 表别名
     */
    private SqlWrapper(String table, String alias) {
        this.table = table;
        this.alias = alias;
    }

    /**
     * 使用默认别名创建查询构造器。
     *
     * @param table 表名，可包含 schema
     * @return 查询构造器
     */
    public static SqlWrapper create(String table) {
        return create(table, DEFAULT_ALIAS);
    }

    /**
     * 使用指定别名创建查询构造器。
     *
     * @param table 表名，可包含 schema
     * @param alias 表别名
     * @return 查询构造器
     */
    public static SqlWrapper create(String table, String alias) {
        if (table == null || table.isBlank()) {
            throw new IllegalArgumentException(
                    "Table must not be blank"
            );
        }

        if (alias == null || alias.isBlank()) {
            throw new IllegalArgumentException(
                    "Alias must not be blank"
            );
        }

        return new SqlWrapper(table.trim(), alias.trim());
    }

    /**
     * 获取查询表名。
     *
     * @return 表名
     */
    public String getTable() {
        return table;
    }

    /**
     * 获取表别名。
     *
     * @return 表别名
     */
    public String getAlias() {
        return alias;
    }

    /**
     * 指定 select 列或表达式。
     *
     * <p>传入内容原样使用，可包含聚合函数和列别名；未调用时默认
     * 查询 {@code 别名.*}。</p>
     *
     * @param columns 列或表达式
     * @return 当前构造器
     */
    public SqlWrapper select(String... columns) {
        if (columns != null) {
            for (String column : columns) {
                if (column != null && !column.isBlank()) {
                    selectColumns.add(column.trim());
                }
            }
        }

        return this;
    }

    /**
     * 添加等于条件；值为 {@code null} 时等价于 {@link #isNull(String)}。
     *
     * @param column 列名
     * @param value  列值
     * @return 当前构造器
     */
    public SqlWrapper eq(String column, Object value) {
        return value == null
                ? isNull(column)
                : add(column, StandardSqlOperator.EQ, value);
    }

    /**
     * 添加不等于条件；值为 {@code null} 时等价于
     * {@link #isNotNull(String)}。
     *
     * @param column 列名
     * @param value  列值
     * @return 当前构造器
     */
    public SqlWrapper ne(String column, Object value) {
        return value == null
                ? isNotNull(column)
                : add(column, StandardSqlOperator.NE, value);
    }

    /**
     * 添加大于条件。
     *
     * @param column 列名
     * @param value  列值
     * @return 当前构造器
     */
    public SqlWrapper gt(String column, Object value) {
        return add(column, StandardSqlOperator.GT, value);
    }

    /**
     * 添加大于或等于条件。
     *
     * @param column 列名
     * @param value  列值
     * @return 当前构造器
     */
    public SqlWrapper ge(String column, Object value) {
        return add(column, StandardSqlOperator.GE, value);
    }

    /**
     * 添加小于条件。
     *
     * @param column 列名
     * @param value  列值
     * @return 当前构造器
     */
    public SqlWrapper lt(String column, Object value) {
        return add(column, StandardSqlOperator.LT, value);
    }

    /**
     * 添加小于或等于条件。
     *
     * @param column 列名
     * @param value  列值
     * @return 当前构造器
     */
    public SqlWrapper le(String column, Object value) {
        return add(column, StandardSqlOperator.LE, value);
    }

    /**
     * 添加模糊匹配条件，两侧自动补通配符。
     *
     * @param column 列名
     * @param value  匹配值
     * @return 当前构造器
     */
    public SqlWrapper like(String column, String value) {
        return add(
                column,
                StandardSqlOperator.LIKE,
                "%" + requireText(value) + "%"
        );
    }

    /**
     * 添加模糊匹配条件，仅左侧补通配符。
     *
     * @param column 列名
     * @param value  匹配值
     * @return 当前构造器
     */
    public SqlWrapper likeLeft(String column, String value) {
        return add(
                column,
                StandardSqlOperator.LIKE,
                "%" + requireText(value)
        );
    }

    /**
     * 添加模糊匹配条件，仅右侧补通配符。
     *
     * @param column 列名
     * @param value  匹配值
     * @return 当前构造器
     */
    public SqlWrapper likeRight(String column, String value) {
        return add(
                column,
                StandardSqlOperator.LIKE,
                requireText(value) + "%"
        );
    }

    /**
     * 添加不匹配条件，两侧自动补通配符。
     *
     * @param column 列名
     * @param value  匹配值
     * @return 当前构造器
     */
    public SqlWrapper notLike(String column, String value) {
        return add(
                column,
                StandardSqlOperator.NOT_LIKE,
                "%" + requireText(value) + "%"
        );
    }

    /**
     * 添加集合包含条件。
     *
     * <p>集合为空时生成恒假条件，避免产生非法 SQL。</p>
     *
     * @param column 列名
     * @param values 列值集合
     * @return 当前构造器
     */
    public SqlWrapper in(String column, Collection<?> values) {
        if (values == null || values.isEmpty()) {
            return addRaw("1 = 0");
        }

        return add(column, StandardSqlOperator.IN, values);
    }

    /**
     * 添加集合不包含条件。
     *
     * <p>集合为空时条件恒成立，直接忽略。</p>
     *
     * @param column 列名
     * @param values 列值集合
     * @return 当前构造器
     */
    public SqlWrapper notIn(String column, Collection<?> values) {
        if (values == null || values.isEmpty()) {
            return this;
        }

        return add(column, StandardSqlOperator.NOT_IN, values);
    }

    /**
     * 添加闭区间条件。
     *
     * @param column 列名
     * @param start  起始值
     * @param end    结束值
     * @return 当前构造器
     */
    public SqlWrapper between(String column, Object start, Object end) {
        return add(column, StandardSqlOperator.BETWEEN, start, end);
    }

    /**
     * 添加为空条件。
     *
     * @param column 列名
     * @return 当前构造器
     */
    public SqlWrapper isNull(String column) {
        return add(column, StandardSqlOperator.IS_NULL);
    }

    /**
     * 添加不为空条件。
     *
     * @param column 列名
     * @return 当前构造器
     */
    public SqlWrapper isNotNull(String column) {
        return add(column, StandardSqlOperator.IS_NOT_NULL);
    }

    /**
     * 按查询参数上的 {@link QueryCondition} 注解自动追加条件。
     *
     * <p>空值、空白字符串、空集合和空数组会被忽略，具体规则见
     * {@link QueryConditionMapper}。字段名默认按驼峰转下划线规则
     * 还原为列名，可通过 {@link QueryCondition#value()} 显式覆盖。</p>
     *
     * @param param 查询参数，允许为 {@code null}
     * @return 当前构造器
     */
    public SqlWrapper apply(Object param) {
        Map<String, List<QueryConditionEntry>> groups = new LinkedHashMap<>();

        for (QueryConditionEntry entry : QueryConditionMapper.resolve(param)) {
            if (entry.grouped()) {
                groups.computeIfAbsent(
                        entry.group(),
                        key -> new ArrayList<>()
                ).add(entry);
            } else {
                applyEntry(entry);
            }
        }

        groups.values().forEach(entries ->
                anyOf(nested -> entries.forEach(nested::applyEntry)));

        return this;
    }

    /**
     * 映射查询参数的字段名到数据库列名。
     *
     * <p>仅影响 {@link #apply(Object)} 解析出的条件。字段名先按该映射
     * 替换，再执行驼峰转下划线处理，因此映射目标应直接写列名。</p>
     *
     * @param property 查询参数字段名
     * @param column   数据库列名
     * @return 当前构造器
     * @throws IllegalArgumentException 参数为空时抛出
     */
    public SqlWrapper alias(String property, String column) {
        if (property == null || property.isBlank()) {
            throw new IllegalArgumentException(
                    "Property must not be blank"
            );
        }

        if (column == null || column.isBlank()) {
            throw new IllegalArgumentException(
                    "Alias column must not be blank"
            );
        }

        aliases.put(property.trim(), column.trim());

        return this;
    }

    /**
     * 追加原生 SQL 条件片段。
     *
     * <p>片段按 AND 组合，片段不做任何转义，只能传入开发者编写的
     * 静态字符串，禁止拼接用户输入。</p>
     *
     * @param fragment 条件片段
     * @return 当前构造器
     * @throws IllegalArgumentException 片段为空时抛出
     */
    public SqlWrapper raw(String fragment) {
        if (fragment == null || fragment.isBlank()) {
            throw new IllegalArgumentException(
                    "Raw fragment must not be blank"
            );
        }

        return addRaw(fragment.trim());
    }

    /**
     * 追加 {@code exists} 子查询条件。
     *
     * <p>子查询内容原样嵌入 {@code exists (...)}，只能传入开发者编写的
     * 静态 SQL，禁止拼接用户输入。</p>
     *
     * @param subQuery 子查询内容，不包含 {@code exists} 关键字
     * @return 当前构造器
     * @throws IllegalArgumentException 子查询为空时抛出
     */
    public SqlWrapper exists(String subQuery) {
        return exists(subQuery, null);
    }

    /**
     * 追加带命名参数的 {@code exists} 子查询条件。
     *
     * <p>子查询中的 {@code :参数名} 会替换为框架生成的参数名并完成
     * 绑定，子查询结构仍应来自开发者编写的静态 SQL。</p>
     *
     * @param subQuery   子查询内容，不包含 {@code exists} 关键字
     * @param parameters 子查询命名参数，允许为 {@code null}
     * @return 当前构造器
     * @throws IllegalArgumentException 子查询为空时抛出
     */
    public SqlWrapper exists(
            String subQuery,
            Map<String, Object> parameters
    ) {
        return addRaw(
                "exists (" + requireFragment(subQuery) + ")",
                parameters
        );
    }

    /**
     * 追加 {@code not exists} 子查询条件。
     *
     * <p>子查询内容原样嵌入 {@code not exists (...)}，只能传入开发者
     * 编写的静态 SQL，禁止拼接用户输入。</p>
     *
     * @param subQuery 子查询内容，不包含 {@code not exists} 关键字
     * @return 当前构造器
     * @throws IllegalArgumentException 子查询为空时抛出
     */
    public SqlWrapper notExists(String subQuery) {
        return notExists(subQuery, null);
    }

    /**
     * 追加带命名参数的 {@code not exists} 子查询条件。
     *
     * <p>子查询中的 {@code :参数名} 会替换为框架生成的参数名并完成
     * 绑定，子查询结构仍应来自开发者编写的静态 SQL。</p>
     *
     * @param subQuery   子查询内容，不包含 {@code not exists} 关键字
     * @param parameters 子查询命名参数，允许为 {@code null}
     * @return 当前构造器
     * @throws IllegalArgumentException 子查询为空时抛出
     */
    public SqlWrapper notExists(
            String subQuery,
            Map<String, Object> parameters
    ) {
        return addRaw(
                "not exists (" + requireFragment(subQuery) + ")",
                parameters
        );
    }

    /**
     * 应用注解解析出的单个条件。
     *
     * <p>字段名会先经过 {@link #alias(String, String)} 映射，再执行
     * 驼峰转下划线处理。</p>
     *
     * @param entry 查询条件
     * @return 当前构造器
     */
    private SqlWrapper applyEntry(QueryConditionEntry entry) {
        applyCondition(
                resolveAlias(entry.field()),
                entry.operator(),
                entry.value(),
                entry.second()
        );

        return this;
    }

    /**
     * 应用单个条件。
     *
     * @param field    字段名
     * @param operator 条件运算符
     * @param value    条件值
     * @param second   区间结束值
     */
    private void applyCondition(
            String field,
            ConditionOperator operator,
            Object value,
            Object second
    ) {
        String column = toColumn(field);

        switch (operator) {
            case IS_NULL -> isNull(column);
            case IS_NOT_NULL -> isNotNull(column);
            case BETWEEN -> between(column, value, second);
            case IN -> in(column, operator.toCollection(value));
            case NOT_IN -> notIn(column, operator.toCollection(value));
            default -> add(
                    column,
                    StandardSqlOperator.of(operator),
                    operator.decorate(value)
            );
        }
    }

    /**
     * 添加自定义运算符条件。
     *
     * @param column   列名
     * @param operator 运算符
     * @param values   运算符参数
     * @return 当前构造器
     */
    public SqlWrapper add(
            String column,
            SqlOperator operator,
            Object... values
    ) {
        if (column == null || column.isBlank()) {
            throw new IllegalArgumentException(
                    "Column must not be blank"
            );
        }

        if (operator == null) {
            throw new IllegalArgumentException(
                    "Operator must not be null"
            );
        }

        Object[] boundValues = values == null
                ? new Object[0]
                : values;

        if (boundValues.length != operator.parameterCount()) {
            throw new IllegalArgumentException(
                    "Operator expects " + operator.parameterCount()
                            + " value(s), but got "
                            + boundValues.length
            );
        }

        nodes.add(
                new ConditionNode(
                        Connector.AND,
                        operator,
                        path(column),
                        boundValues
                )
        );

        return this;
    }

    /**
     * 添加嵌套 AND 条件分组。
     *
     * @param nested 分组条件
     * @return 当前构造器
     */
    public SqlWrapper and(Consumer<SqlWrapper> nested) {
        return addGroup(Connector.AND, Connector.AND, nested);
    }

    /**
     * 添加嵌套 OR 条件分组。
     *
     * @param nested 分组条件
     * @return 当前构造器
     */
    public SqlWrapper or(Consumer<SqlWrapper> nested) {
        return addGroup(Connector.OR, Connector.AND, nested);
    }

    /**
     * 添加 OR 条件分组。
     *
     * <p>与 {@link #or(Consumer)} 不同，分组内部的条件也按 OR 组合，
     * 分组整体与前后的条件按 AND 组合，例如
     * {@code status = :p1 and (order_no like :p2 or receiver like :p3)}。</p>
     *
     * @param nested 分组条件
     * @return 当前构造器
     */
    public SqlWrapper anyOf(Consumer<SqlWrapper> nested) {
        return addGroup(Connector.AND, Connector.OR, nested);
    }

    /**
     * 追加分组列。
     *
     * @param columns 列名
     * @return 当前构造器
     */
    public SqlWrapper groupBy(String... columns) {
        if (columns != null) {
            for (String column : columns) {
                if (column != null && !column.isBlank()) {
                    groupByColumns.add(column.trim());
                }
            }
        }

        return this;
    }

    /**
     * 设置 {@code having} 条件片段。
     *
     * <p>片段原样追加到 {@code group by} 之后，仅对分组查询有效。
     * 只能传入开发者编写的静态 SQL，禁止拼接用户输入。重复调用会
     * 覆盖之前的值。统计语句已按子查询包装，分组和 having 会被
     * 正确计入总数。</p>
     *
     * @param fragment having 条件片段
     * @return 当前构造器
     * @throws IllegalArgumentException 片段为空时抛出
     */
    public SqlWrapper having(String fragment) {
        if (fragment == null || fragment.isBlank()) {
            throw new IllegalArgumentException(
                    "Having fragment must not be blank"
            );
        }

        this.having = fragment.trim();

        return this;
    }

    /**
     * 追加升序排序。
     *
     * @param columns 列名
     * @return 当前构造器
     */
    public SqlWrapper orderByAsc(String... columns) {
        return orderBy(true, columns);
    }

    /**
     * 追加降序排序。
     *
     * @param columns 列名
     * @return 当前构造器
     */
    public SqlWrapper orderByDesc(String... columns) {
        return orderBy(false, columns);
    }

    /**
     * 追加 Spring Data 排序规则。
     *
     * @param sort 排序规则；为 {@code null} 或未排序时忽略
     * @return 当前构造器
     */
    public SqlWrapper orderBy(Sort sort) {
        if (sort == null || sort.isUnsorted()) {
            return this;
        }

        sort.forEach(order -> orders.add(
                new OrderItem(
                        path(order.getProperty()),
                        order.isAscending()
                )
        ));

        return this;
    }

    /**
     * 构建不可变查询描述。
     *
     * <p>每次调用都会重新分配参数名，可重复构建。</p>
     *
     * @return 查询描述
     */
    public SqlQuery build() {
        BuildContext context = new BuildContext();
        String baseSql = render(context);

        String countSql = "select count(*) from ("
                + baseSql + ") " + COUNT_ALIAS;

        Map<String, Object> parameters =
                Collections.unmodifiableMap(
                        new LinkedHashMap<>(context.parameters)
                );

        return new SqlQuery(
                baseSql,
                countSql,
                parameters,
                renderOrders(unions.isEmpty())
        );
    }

    /**
     * 渲染完整查询，包含 union 子查询。
     *
     * @param context 共享的构建上下文
     * @return 查询语句
     */
    private String render(BuildContext context) {
        StringBuilder sql = new StringBuilder(renderPart(context));

        for (UnionPart part : unions) {
            SqlWrapper other = part.wrapper();

            if (other.hasUnion()) {
                throw new IllegalArgumentException(
                        "Nested union is not supported"
                );
            }

            if (!other.orders.isEmpty()) {
                throw new IllegalArgumentException(
                        "Union part must not contain order by"
                );
            }

            sql.append(part.all() ? " union all " : " union ")
                    .append(other.renderPart(context));
        }

        return sql.toString();
    }

    /**
     * 渲染不含 union 与排序的单段查询。
     *
     * @param context 共享的构建上下文
     * @return 查询语句
     */
    private String renderPart(BuildContext context) {
        String where = renderNodes(nodes, context);
        String select = selectColumns.isEmpty()
                ? alias + ".*"
                : String.join(", ", selectColumns);

        StringBuilder sql = new StringBuilder("select ")
                .append(select)
                .append(" from ")
                .append(table)
                .append(' ')
                .append(alias);

        if (!where.isEmpty()) {
            sql.append(" where ").append(where);
        }

        if (!groupByColumns.isEmpty()) {
            List<String> groups = groupByColumns.stream()
                    .map(this::path)
                    .toList();

            sql.append(" group by ").append(String.join(", ", groups));
        }

        if (having != null) {
            sql.append(" having ").append(having);
        }

        return sql.toString();
    }

    /**
     * 追加 union 子查询。
     *
     * @param all    是否使用 {@code union all}
     * @param others 子查询构造器
     * @return 当前构造器
     */
    private SqlWrapper addUnions(boolean all, SqlWrapper... others) {
        if (others == null) {
            return this;
        }

        for (SqlWrapper other : others) {
            if (other == null) {
                throw new IllegalArgumentException(
                        "Union part must not be null"
                );
            }

            if (other.hasUnion()) {
                throw new IllegalArgumentException(
                        "Nested union is not supported"
                );
            }

            if (!other.orders.isEmpty()) {
                throw new IllegalArgumentException(
                        "Union part must not contain order by"
                );
            }

            unions.add(new UnionPart(all, other));
        }

        return this;
    }

    /**
     * 添加条件分组。
     *
     * @param connector 与前后条件的连接符
     * @param innerConnector 分组内部连接符
     * @param nested    分组条件
     * @return 当前构造器
     */
    private SqlWrapper addGroup(
            Connector connector,
            Connector innerConnector,
            Consumer<SqlWrapper> nested
    ) {
        if (nested == null) {
            throw new IllegalArgumentException(
                    "Nested wrapper must not be null"
            );
        }

        SqlWrapper child = new SqlWrapper(table, alias);
        child.aliases.putAll(aliases);
        nested.accept(child);

        if (!child.nodes.isEmpty()) {
            nodes.add(
                    new GroupNode(connector, child.nodes, innerConnector)
            );
        }

        return this;
    }

    /**
     * 添加恒真或恒假条件。
     *
     * @param fragment 条件片段
     * @return 当前构造器
     */
    private SqlWrapper addRaw(String fragment) {
        return addRaw(fragment, null);
    }

    /**
     * 添加带命名参数的静态条件片段。
     *
     * @param fragment   条件片段
     * @param parameters 命名参数，允许为 {@code null}
     * @return 当前构造器
     */
    private SqlWrapper addRaw(
            String fragment,
            Map<String, Object> parameters
    ) {
        nodes.add(
                new RawNode(
                        Connector.AND,
                        fragment,
                        parameters == null
                                ? Collections.emptyMap()
                                : new LinkedHashMap<>(parameters)
                )
        );

        return this;
    }

    /**
     * 追加 {@code union} 子查询。
     *
     * <p>子查询可以来自另一个 {@link SqlWrapper}，各子查询的 select
     * 列数量和顺序必须一致。子查询自身的排序会被拒绝，需要排序时在
     * 当前构造器上调用排序方法，作用于整个 union 结果。</p>
     *
     * <pre>{@code
     * SqlWrapper archived = SqlWrapper.create("t_order_archive", "a")
     *         .select("a.id", "a.order_no");
     *
     * SqlWrapper wrapper = SqlWrapper.create("t_order", "o")
     *         .select("o.id", "o.order_no")
     *         .union(archived)
     *         .orderByDesc("id");
     * }</pre>
     *
     * @param others 子查询构造器，不能为 {@code null}
     * @return 当前构造器
     * @throws IllegalArgumentException 子查询为空、包含排序或嵌套 union 时抛出
     */
    public SqlWrapper union(SqlWrapper... others) {
        return addUnions(false, others);
    }

    /**
     * 追加 {@code union all} 子查询。
     *
     * <p>与 {@link #union(SqlWrapper...)} 的区别是不去重，可用于合并
     * 多张结构相同的数据表。</p>
     *
     * @param others 子查询构造器，不能为 {@code null}
     * @return 当前构造器
     * @throws IllegalArgumentException 子查询为空、包含排序或嵌套 union 时抛出
     */
    public SqlWrapper unionAll(SqlWrapper... others) {
        return addUnions(true, others);
    }

    /**
     * 判断是否包含 union 子查询。
     *
     * @return 包含时返回 {@code true}
     */
    public boolean hasUnion() {
        return !unions.isEmpty();
    }

    /**
     * 获取排序时可用的表别名。
     *
     * <p>union 查询的排序作用于结果集，不能带表别名，因此返回
     * {@code null}，由调用方按输出列名排序。</p>
     *
     * @return 表别名；union 查询返回 {@code null}
     */
    public String getSortAlias() {
        return unions.isEmpty() ? alias : null;
    }

    /**
     * 追加排序项。
     *
     * @param ascending 是否升序
     * @param columns   列名
     * @return 当前构造器
     */
    private SqlWrapper orderBy(boolean ascending, String... columns) {
        if (columns != null) {
            for (String column : columns) {
                if (column != null && !column.isBlank()) {
                    orders.add(new OrderItem(path(column), ascending));
                }
            }
        }

        return this;
    }

    /**
     * 将驼峰字段名转换为下划线列名。
     *
     * <p>已经是下划线形式的名称保持不变；包含点号的路径逐段转换。</p>
     *
     * @param field 字段名
     * @return 列名
     */
    private static String toColumn(String field) {
        StringBuilder column = new StringBuilder(field.length() + 4);

        for (int i = 0; i < field.length(); i++) {
            char ch = field.charAt(i);

            if (Character.isUpperCase(ch)) {
                char previous = i == 0 ? '.' : field.charAt(i - 1);

                if (previous != '_' && previous != '.') {
                    column.append('_');
                }

                column.append(Character.toLowerCase(ch));
                continue;
            }

            column.append(ch);
        }

        return column.toString();
    }

    /**
     * 将简单列名转换为带表别名的列路径。
     *
     * @param column 列名或表达式
     * @return 完整列路径
     */
    private String path(String column) {
        if (column == null || column.isBlank()) {
            throw new IllegalArgumentException(
                    "Column must not be blank"
            );
        }

        String value = column.trim();

        return value.matches(SIMPLE_COLUMN)
                ? alias + "." + value
                : value;
    }

    /**
     * 渲染排序片段。
     *
     * @param prefixAlias 是否为简单列名补全表别名
     * @return 排序片段；没有排序时返回 {@code null}
     */
    private String renderOrders(boolean prefixAlias) {
        if (orders.isEmpty()) {
            return null;
        }

        List<String> parts = new ArrayList<>(orders.size());

        for (OrderItem order : orders) {
            parts.add(
                    renderOrderPath(order.path(), prefixAlias)
                            + (order.ascending() ? " asc" : " desc")
            );
        }

        return String.join(", ", parts);
    }

    /**
     * 渲染排序字段路径。
     *
     * <p>union 查询的排序作用于结果集，需要去掉表别名前缀。</p>
     *
     * @param path        排序字段路径
     * @param prefixAlias 是否保留表别名
     * @return 排序字段
     */
    private String renderOrderPath(String path, boolean prefixAlias) {
        if (prefixAlias) {
            return path;
        }

        String prefix = alias + ".";

        return path.startsWith(prefix)
                ? path.substring(prefix.length())
                : path;
    }

    /**
     * 渲染条件节点列表。
     *
     * @param nodes   条件节点
     * @param context 构建上下文
     * @return 条件片段
     */
    private static String renderNodes(
            List<Node> nodes,
            BuildContext context
    ) {
        return renderNodes(nodes, context, null);
    }

    /**
     * 按指定连接符渲染条件节点。
     *
     * @param nodes     条件节点
     * @param context   构建上下文
     * @param connector 强制连接符；为 {@code null} 时使用节点自身连接符
     * @return 条件片段
     */
    private static String renderNodes(
            List<Node> nodes,
            BuildContext context,
            Connector connector
    ) {
        StringBuilder fragment = new StringBuilder();

        for (Node node : nodes) {
            String rendered = node.render(context);

            if (rendered.isEmpty()) {
                continue;
            }

            if (fragment.length() > 0) {
                Connector actual = connector == null
                        ? node.connector()
                        : connector;

                fragment.append(' ')
                        .append(actual.keyword)
                        .append(' ');
            }

            fragment.append(rendered);
        }

        return fragment.toString();
    }

    /**
     * 解析查询参数字段对应的列名。
     *
     * @param field 查询参数字段名
     * @return 映射后的列名；未配置映射时返回原值
     */
    private String resolveAlias(String field) {
        return aliases.getOrDefault(field, field);
    }

    /**
     * 校验原生子查询片段。
     *
     * @param fragment 子查询片段
     * @return 去除首尾空白后的片段
     * @throws IllegalArgumentException 片段为空时抛出
     */
    private static String requireFragment(String fragment) {
        if (fragment == null || fragment.isBlank()) {
            throw new IllegalArgumentException(
                    "Sub query must not be blank"
            );
        }

        return fragment.trim();
    }

    /**
     * 校验模糊匹配值。
     *
     * @param value 匹配值
     * @return 原始值
     */
    private static String requireText(String value) {
        if (value == null) {
            throw new IllegalArgumentException(
                    "Like value must not be null"
            );
        }

        return value;
    }

    /** 条件连接符。 */
    private enum Connector {
        /** 与。 */
        AND("and"),
        /** 或。 */
        OR("or");

        /** SQL 关键字。 */
        private final String keyword;

        /**
         * 创建连接符。
         *
         * @param keyword SQL 关键字
         */
        Connector(String keyword) {
            this.keyword = keyword;
        }
    }

    /** 条件树节点。 */
    private interface Node {

        /**
         * 获取与前一节点的连接符。
         *
         * @return 连接符
         */
        Connector connector();

        /**
         * 渲染节点片段。
         *
         * @param context 构建上下文
         * @return SQL 片段
         */
        String render(BuildContext context);
    }

    /**
     * 条件节点。
     *
     * @param connector 连接符
     * @param operator  运算符
     * @param path      列路径
     * @param values    参数值
     */
    private record ConditionNode(
            Connector connector,
            SqlOperator operator,
            String path,
            Object[] values
    ) implements Node {

        @Override
        public String render(BuildContext context) {
            return operator.render(path, context.bind(values));
        }
    }

    /**
     * 恒真或恒假节点。
     *
     * @param connector  连接符
     * @param fragment   条件片段
     * @param parameters 命名参数
     */
    private record RawNode(
            Connector connector,
            String fragment,
            Map<String, Object> parameters
    ) implements Node {

        @Override
        public String render(BuildContext context) {
            String rendered = fragment;

            for (Map.Entry<String, Object> entry : parameters.entrySet()) {
                String name = context.bind(entry.getValue());

                rendered = rendered.replaceAll(
                        ":" + Pattern.quote(entry.getKey())
                                + "(?![A-Za-z0-9_])",
                        ":" + name
                );
            }

            return rendered;
        }
    }

    /**
     * 条件分组节点。
     *
     * @param connector 连接符
     * @param children  子节点
     * @param innerConnector 分组内部连接符
     */
    private record GroupNode(
            Connector connector,
            List<Node> children,
            Connector innerConnector
    ) implements Node {

        @Override
        public String render(BuildContext context) {
            String fragment = renderNodes(
                    children,
                    context,
                    innerConnector
            );

            return fragment.isEmpty()
                    ? ""
                    : "(" + fragment + ")";
        }
    }

    /**
     * 排序项。
     *
     * @param path      列路径
     * @param ascending 是否升序
     */
    private record OrderItem(String path, boolean ascending) {
    }

    /**
     * union 子查询。
     *
     * @param all     是否使用 {@code union all}
     * @param wrapper 子查询构造器
     */
    private record UnionPart(boolean all, SqlWrapper wrapper) {
    }

    /** 构建上下文，负责参数命名与收集。 */
    private static final class BuildContext {

        /** 命名参数。 */
        private final Map<String, Object> parameters =
                new LinkedHashMap<>();

        /** 参数序号。 */
        private int index;

        /**
         * 绑定参数并返回参数名。
         *
         * @param values 参数值
         * @return 参数名列表
         */
        private List<String> bind(Object[] values) {
            List<String> names = new ArrayList<>(values.length);

            for (Object value : values) {
                names.add(bind(value));
            }

            return names;
        }

        /**
         * 绑定单个参数并返回参数名。
         *
         * @param value 参数值
         * @return 参数名
         */
        private String bind(Object value) {
            String name = "p" + (++index);
            parameters.put(name, value);

            return name;
        }
    }
}
