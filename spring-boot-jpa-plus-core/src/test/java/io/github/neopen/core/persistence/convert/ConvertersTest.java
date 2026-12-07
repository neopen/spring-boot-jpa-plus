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
package io.github.neopen.core.persistence.convert;

import io.github.neopen.core.exception.JpaPlusException;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Convert;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.format.annotation.DateTimeFormat;

import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.Period;
import java.time.Year;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Queue;
import java.util.Set;
import java.util.SortedSet;
import java.util.TreeSet;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * 属性值转换入口测试。
 *
 * <p>覆盖内置标量、枚举、时间、集合、数组、自定义转换器与 JPA
 * {@link Convert} 转换器的行为及失败路径。</p>
 */
class ConvertersTest {

    /** 每个用例结束后清理全局注册的转换器。 */
    private final List<PropertyConverter> registered = new ArrayList<>();

    /**
     * 清理自定义转换器，避免影响其他用例。
     */
    @AfterEach
    void cleanup() {
        registered.forEach(Converters::unregister);
        registered.clear();
    }

    /**
     * 验证空值与空上下文。
     */
    @Test
    void shouldHandleNullValueAndContext() {
        assertThat(Converters.convert(null, context(String.class)))
                .isNull();

        assertThatThrownBy(() -> Converters.convert("x", null))
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("Conversion context");
    }

    /**
     * 验证自定义转换器参数校验与移除。
     */
    @Test
    void shouldValidateCustomConverterRegistration() {
        assertThatThrownBy(() -> Converters.register(null))
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("Converter must not be null");

        PropertyConverter converter = (value, ctx) -> value;
        assertThat(Converters.unregister(converter)).isFalse();
    }

    /**
     * 验证类型一致时直接返回原值。
     */
    @Test
    void shouldReturnValueWhenTypeMatches() {
        Object value = new Object();

        assertThat(Converters.convert(value, context(Object.class)))
                .isSameAs(value);
    }

    /**
     * 验证字符串目标，包括枚举持久化值。
     */
    @Test
    void shouldConvertToString() {
        assertThat(Converters.convert(42, context(String.class)))
                .isEqualTo("42");
        assertThat(Converters.convert(Status.PAID, context(String.class)))
                .isEqualTo("paid");
        assertThat(Converters.convert(Status.PENDING, context(String.class)))
                .isEqualTo("PENDING");
    }

    /**
     * 验证枚举按声明值、名称与忽略大小写解析。
     */
    @Test
    void shouldConvertToEnum() {
        assertThat(Converters.convert("paid", context(Status.class)))
                .isEqualTo(Status.PAID);
        assertThat(Converters.convert("CANCELLED", context(Status.class)))
                .isEqualTo(Status.CANCELLED);
        assertThat(Converters.convert("Pending", context(Status.class)))
                .isEqualTo(Status.PENDING);

        assertThatThrownBy(() -> Converters.convert(
                "unknown",
                context(Status.class)
        )).isInstanceOf(JpaPlusException.class)
                .hasMessageContaining("Cannot convert value to");
    }

    /**
     * 验证数值目标之间的转换。
     */
    @Test
    void shouldConvertNumbers() {
        assertThat(Converters.convert(" 42 ", context(Integer.class)))
                .isEqualTo(42);
        assertThat(Converters.convert(42, context(Long.class)))
                .isEqualTo(42L);
        assertThat(Converters.convert("3.5", context(Double.class)))
                .isEqualTo(3.5D);
        assertThat(Converters.convert(3.5D, context(Float.class)))
                .isEqualTo(3.5F);
        assertThat(Converters.convert("7", context(Short.class)))
                .isEqualTo((short) 7);
        assertThat(Converters.convert("8", context(Byte.class)))
                .isEqualTo((byte) 8);
        assertThat(Converters.convert("9", context(int.class)))
                .isEqualTo(9);
        assertThat(Converters.convert("1.5", context(BigDecimal.class)))
                .isEqualTo(new BigDecimal("1.5"));
        assertThat(Converters.convert(
                "12345678901234567890",
                context(BigInteger.class)
        )).isEqualTo(new BigInteger("12345678901234567890"));
        assertThat(Converters.convert(5L, context(BigInteger.class)))
                .isEqualTo(BigInteger.valueOf(5L));

        assertThatThrownBy(() -> Converters.convert(
                "not-a-number",
                context(Integer.class)
        )).isInstanceOf(JpaPlusException.class)
                .hasMessageContaining("Cannot convert value");
    }

    /**
     * 验证布尔字面量与数值转换。
     */
    @Test
    void shouldConvertBoolean() {
        assertThat((Boolean) Converters.convert("1", context(Boolean.class)))
                .isTrue();
        assertThat((Boolean) Converters.convert(
                "YES",
                context(Boolean.class)
        )).isTrue();
        assertThat((Boolean) Converters.convert("on", context(Boolean.class)))
                .isTrue();
        assertThat((Boolean) Converters.convert(2, context(Boolean.class)))
                .isTrue();
        assertThat((Boolean) Converters.convert(
                "0",
                context(boolean.class)
        )).isFalse();
        assertThat((Boolean) Converters.convert(
                "off",
                context(Boolean.class)
        )).isFalse();
        assertThat((Boolean) Converters.convert(0, context(Boolean.class)))
                .isFalse();

        assertThatThrownBy(() -> Converters.convert(
                "maybe",
                context(Boolean.class)
        )).isInstanceOf(JpaPlusException.class)
                .hasMessageContaining("Cannot convert value to Boolean");
    }

    /**
     * 验证字符转换。
     */
    @Test
    void shouldConvertCharacter() {
        assertThat(Converters.convert("abc", context(Character.class)))
                .isEqualTo('a');
        assertThat(Converters.convert("", context(Character.class)))
                .isNull();
    }

    /**
     * 验证 UUID 转换及非法值。
     */
    @Test
    void shouldConvertUuid() {
        UUID uuid = UUID.randomUUID();

        assertThat(Converters.convert(uuid.toString(), context(UUID.class)))
                .isEqualTo(uuid);

        assertThatThrownBy(() -> Converters.convert(
                "not-a-uuid",
                context(UUID.class)
        )).isInstanceOf(JpaPlusException.class)
                .hasMessageContaining("Cannot convert value");
    }

    /**
     * 验证字符串时间解析。
     */
    @Test
    void shouldConvertTemporalFromString() {
        assertThat(Converters.convert(
                "2024-01-02",
                context(LocalDate.class)
        )).isEqualTo(LocalDate.of(2024, 1, 2));

        assertThat(Converters.convert(
                "2024-01-02 03:04:05",
                context(LocalDateTime.class)
        )).isEqualTo(LocalDateTime.of(2024, 1, 2, 3, 4, 5));

        assertThat(Converters.convert(
                "03:04:05",
                context(LocalTime.class)
        )).isEqualTo(LocalTime.of(3, 4, 5));

        assertThat(Converters.convert(
                "2024-01",
                context(YearMonth.class)
        )).isEqualTo(YearMonth.of(2024, 1));

        assertThat(Converters.convert("2024", context(Year.class)))
                .isEqualTo(Year.of(2024));

        assertThat(Converters.convert("PT1H", context(Duration.class)))
                .isEqualTo(Duration.ofHours(1));

        assertThat(Converters.convert("P1D", context(Period.class)))
                .isEqualTo(Period.ofDays(1));
    }

    /**
     * 验证非字符串时间值之间的转换。
     */
    @Test
    void shouldConvertTemporalBetweenTypes() {
        Instant instant = Instant.parse("2024-01-02T03:04:05Z");
        LocalDateTime expected = LocalDateTime.ofInstant(
                instant,
                ZoneId.systemDefault()
        );

        assertThat(Converters.convert(instant, context(Date.class)))
                .isEqualTo(Date.from(instant));
        assertThat(Converters.convert(
                Date.from(instant),
                context(LocalDateTime.class)
        )).isEqualTo(expected);
        assertThat(Converters.convert(
                instant,
                context(LocalDate.class)
        )).isEqualTo(expected.toLocalDate());
        assertThat(Converters.convert(
                instant,
                context(Instant.class)
        )).isEqualTo(instant);
        assertThat(Converters.convert(
                instant.atOffset(java.time.ZoneOffset.UTC),
                context(OffsetDateTime.class)
        )).isEqualTo(instant.atOffset(java.time.ZoneOffset.UTC));
        assertThat(Converters.convert(
                expected.atZone(ZoneId.systemDefault()),
                context(ZonedDateTime.class)
        )).isEqualTo(expected.atZone(ZoneId.systemDefault()));

        LocalDateTime dateTime = LocalDateTime.of(2024, 5, 6, 7, 8);
        long millis = dateTime.atZone(ZoneId.systemDefault())
                .toInstant()
                .toEpochMilli();

        assertThat(Converters.convert(millis, context(LocalDateTime.class)))
                .isEqualTo(dateTime);
        assertThat(Converters.convert(dateTime, context(Date.class)))
                .isEqualTo(Date.from(
                        dateTime.atZone(ZoneId.systemDefault()).toInstant()
                ));
    }

    /**
     * 验证非法时间值与自定义格式。
     *
     * @throws NoSuchFieldException 测试字段缺失时抛出
     */
    @Test
    void shouldRejectInvalidTemporalAndHonourFormat()
            throws NoSuchFieldException {
        assertThatThrownBy(() -> Converters.convert(
                "not-a-date",
                context(LocalDate.class)
        )).isInstanceOf(JpaPlusException.class)
                .hasMessageContaining("Cannot convert value");

        Field field = FormatHolder.class.getDeclaredField("customDate");

        assertThat(Converters.convert(
                "02/01/2024",
                new ConversionContext(
                        "customDate",
                        LocalDate.class,
                        LocalDate.class,
                        field
                )
        )).isEqualTo(LocalDate.of(2024, 1, 2));
    }

    /**
     * 验证集合目标按元素泛型转换。
     */
    @Test
    void shouldConvertCollections() {
        List<Integer> list = convertTo(
                List.of("1", "2"),
                List.class,
                Integer.class
        );

        assertThat(list).isInstanceOf(ArrayList.class)
                .containsExactly(1, 2);

        Set<Integer> set = convertTo(
                List.of("1", "2", "2"),
                Set.class,
                Integer.class
        );

        assertThat(set).isInstanceOf(LinkedHashSet.class)
                .containsExactly(1, 2);

        SortedSet<Integer> sorted = convertTo(
                List.of("3", "1"),
                SortedSet.class,
                Integer.class
        );

        assertThat(sorted).isInstanceOf(TreeSet.class)
                .containsExactly(1, 3);

        Queue<Integer> queue = convertTo(
                List.of("1", "2"),
                Queue.class,
                Integer.class
        );

        assertThat(queue).isInstanceOf(ArrayDeque.class)
                .containsExactly(1, 2);

        Collection<String> concrete = convertTo(
                List.of(1, 2),
                ArrayList.class,
                String.class
        );

        assertThat(concrete).isInstanceOf(ArrayList.class)
                .containsExactly("1", "2");
    }

    /**
     * 验证数组目标按组件类型转换。
     */
    @Test
    void shouldConvertArrays() {
        assertThat(Converters.convert(
                List.of("1", "2"),
                context(Integer[].class)
        )).isEqualTo(new Integer[]{1, 2});

        assertThat(Converters.convert(
                List.of("3", "4"),
                context(int[].class)
        )).isEqualTo(new int[]{3, 4});

        assertThat(Converters.convert(
                List.of(5, 6),
                context(String[].class)
        )).isEqualTo(new String[]{"5", "6"});

        assertThat(Converters.convert(
                java.util.Arrays.asList("1", null),
                context(long[].class)
        )).isEqualTo(new long[]{1L, 0L});
    }

    /**
     * 验证自定义转换器优先生效。
     */
    @Test
    void shouldPreferCustomConverter() {
        PropertyConverter converter = new PropertyConverter() {

            /**
             * 仅处理字符串目标。
             *
             * @param ctx   转换上下文
             * @param value 原始值
             * @return 是否支持
             */
            @Override
            public boolean supports(ConversionContext ctx, Object value) {
                return ctx.targetType() == String.class;
            }

            /**
             * 返回固定前缀。
             *
             * @param value 原始值
             * @param ctx   转换上下文
             * @return 转换结果
             */
            @Override
            public Object convert(Object value, ConversionContext ctx) {
                return "custom:" + value;
            }
        };

        Converters.register(converter);
        registered.add(converter);

        assertThat(Converters.convert(7, context(String.class)))
                .isEqualTo("custom:7");

        assertThat(Converters.unregister(converter)).isTrue();
    }

    /**
     * 验证 JPA {@link Convert} 转换器与禁用转换。
     *
     * @throws NoSuchFieldException 测试字段缺失时抛出
     */
    @Test
    void shouldApplyJpaConverter() throws NoSuchFieldException {
        Field enabled = JpaHolder.class.getDeclaredField("enabled");
        Field disabled = JpaHolder.class.getDeclaredField("disabled");

        assertThat(Converters.convert(
                "10",
                new ConversionContext(
                        "enabled",
                        Integer.class,
                        Integer.class,
                        enabled
                )
        )).isEqualTo(20);

        assertThat(Converters.convert(
                "10",
                new ConversionContext(
                        "disabled",
                        Integer.class,
                        Integer.class,
                        disabled
                )
        )).isEqualTo(10);
    }

    /**
     * 验证 JPA 转换器失败与无法实例化时抛出异常。
     *
     * @throws NoSuchFieldException 测试字段缺失时抛出
     */
    @Test
    void shouldReportJpaConverterFailures() throws NoSuchFieldException {
        Field failing = JpaHolder.class.getDeclaredField("failing");
        Field noConstructor = JpaHolder.class.getDeclaredField(
                "noConstructor"
        );

        assertThatThrownBy(() -> Converters.convert(
                "x",
                new ConversionContext(
                        "failing",
                        String.class,
                        String.class,
                        failing
                )
        )).isInstanceOf(JpaPlusException.class)
                .hasMessageContaining("Cannot convert value of type");

        assertThatThrownBy(() -> Converters.convert(
                "x",
                new ConversionContext(
                        "noConstructor",
                        String.class,
                        String.class,
                        noConstructor
                )
        )).isInstanceOf(JpaPlusException.class)
                .hasMessageContaining("no-arg constructor");
    }

    /**
     * 验证无法转换的目标类型。
     */
    @Test
    void shouldRejectUnsupportedTarget() {
        assertThatThrownBy(() -> Converters.convert(
                "x",
                context(Runnable.class)
        )).isInstanceOf(JpaPlusException.class)
                .hasMessageContaining("Cannot convert value");
    }

    /**
     * 创建转换上下文。
     *
     * @param target 目标类型
     * @return 转换上下文
     */
    private static ConversionContext context(Class<?> target) {
        return new ConversionContext("value", target, target, null);
    }

    /**
     * 转换到集合类型。
     *
     * @param value       原始集合
     * @param target      集合类型
     * @param elementType 元素类型
     * @param <T>         结果类型
     * @return 转换结果
     */
    @SuppressWarnings("unchecked")
    private static <T> T convertTo(
            Collection<?> value,
            Class<?> target,
            Class<?> elementType
    ) {
        java.lang.reflect.Type generic = new ParameterizedTypeImpl(
                target,
                elementType
        );

        return (T) Converters.convert(
                value,
                new ConversionContext("value", target, generic, null)
        );
    }

    /**
     * 简化参数化类型构造。
     */
    private static final class ParameterizedTypeImpl
            implements java.lang.reflect.ParameterizedType {

        /** 原始类型。 */
        private final Class<?> raw;

        /** 类型参数。 */
        private final Class<?>[] arguments;

        /**
         * 创建参数化类型。
         *
         * @param raw       原始类型
         * @param arguments 类型参数
         */
        private ParameterizedTypeImpl(Class<?> raw, Class<?>... arguments) {
            this.raw = raw;
            this.arguments = arguments;
        }

        /**
         * 获取类型参数。
         *
         * @return 类型参数
         */
        @Override
        public java.lang.reflect.Type[] getActualTypeArguments() {
            return arguments;
        }

        /**
         * 获取原始类型。
         *
         * @return 原始类型
         */
        @Override
        public java.lang.reflect.Type getRawType() {
            return raw;
        }

        /**
         * 获取所属类型。
         *
         * @return 所属类型
         */
        @Override
        public java.lang.reflect.Type getOwnerType() {
            return null;
        }
    }

    /**
     * 枚举持久化值测试类型。
     */
    enum Status {

        /** 已支付。 */
        @EnumValue("paid")
        PAID,

        /** 已取消。 */
        @EnumValue("cancelled")
        CANCELLED,

        /** 待支付，未声明值时使用名称。 */
        PENDING
    }

    /**
     * 自定义时间格式持有者。
     */
    static class FormatHolder {

        /** 使用自定义日期格式的字段。 */
        @DateTimeFormat(pattern = "dd/MM/yyyy")
        private LocalDate customDate;

        /**
         * 创建持有者。
         */
        FormatHolder() {
        }
    }

    /**
     * JPA 转换器持有者。
     */
    static class JpaHolder {

        /** 启用转换。 */
        @Convert(converter = DoubleConverter.class)
        private Integer enabled;

        /** 禁用转换。 */
        @Convert(converter = DoubleConverter.class, disableConversion = true)
        private Integer disabled;

        /** 转换器抛出异常。 */
        @Convert(converter = FailingConverter.class)
        private String failing;

        /** 转换器缺少无参构造器。 */
        @Convert(converter = NoConstructorConverter.class)
        private String noConstructor;

        /**
         * 创建持有者。
         */
        JpaHolder() {
        }
    }

    /**
     * 将字符串解析为两倍的整数。
     */
    public static class DoubleConverter
            implements AttributeConverter<Integer, String> {

        /**
         * 创建转换器。
         */
        public DoubleConverter() {
        }

        /**
         * 转换为数据库列值。
         *
         * @param attribute 实体属性
         * @return 列值
         */
        @Override
        public String convertToDatabaseColumn(Integer attribute) {
            return String.valueOf(attribute);
        }

        /**
         * 转换回实体属性。
         *
         * @param dbData 列值
         * @return 实体属性
         */
        @Override
        public Integer convertToEntityAttribute(String dbData) {
            return Integer.valueOf(dbData) * 2;
        }
    }

    /**
     * 始终失败的转换器。
     */
    public static class FailingConverter
            implements AttributeConverter<String, String> {

        /**
         * 创建转换器。
         */
        public FailingConverter() {
        }

        /**
         * 转换为数据库列值。
         *
         * @param attribute 实体属性
         * @return 列值
         */
        @Override
        public String convertToDatabaseColumn(String attribute) {
            return attribute;
        }

        /**
         * 转换回实体属性。
         *
         * @param dbData 列值
         * @return 实体属性
         */
        @Override
        public String convertToEntityAttribute(String dbData) {
            throw new IllegalStateException("boom");
        }
    }

    /**
     * 缺少无参构造器的转换器。
     */
    public static class NoConstructorConverter
            implements AttributeConverter<String, String> {

        /** 构造参数。 */
        private final String marker;

        /**
         * 创建转换器。
         *
         * @param marker 构造参数
         */
        public NoConstructorConverter(String marker) {
            this.marker = marker;
        }

        /**
         * 转换为数据库列值。
         *
         * @param attribute 实体属性
         * @return 列值
         */
        @Override
        public String convertToDatabaseColumn(String attribute) {
            return marker + attribute;
        }

        /**
         * 转换回实体属性。
         *
         * @param dbData 列值
         * @return 实体属性
         */
        @Override
        public String convertToEntityAttribute(String dbData) {
            return dbData;
        }
    }
}
