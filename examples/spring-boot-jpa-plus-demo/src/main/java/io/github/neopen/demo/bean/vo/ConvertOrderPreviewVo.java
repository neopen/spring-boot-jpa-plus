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
package io.github.neopen.demo.bean.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 参数映射预览结果。
 *
 * <p>返回映射后的字段值，以及未匹配字段和发生过转换的字段，
 * 便于直接观察 {@code ParamMapper} 的实际行为。</p>
 *
 * @author neopen
 * @see <a href="https://github.com/neopen/spring-boot-jpa-plus">GitHub 源码</a>
 * @see <a href="https://jpa.helpenx.com">官网</a>
 */
@Data
public class ConvertOrderPreviewVo {

    /** 主键。开启 ignoreJpaManaged 后应保持服务端预设值。 */
    private Long id;

    /** 版本号。开启 ignoreJpaManaged 后应保持服务端预设值。 */
    private Long version;

    /** 订单编号。 */
    private String orderNo;

    /** 订单总价。 */
    private BigDecimal totalAmount;

    /** 订单日期。 */
    private LocalDate orderDate;

    /** 城市。 */
    private String city;

    /** 详细地址。 */
    private String detail;

    /** 商品引用是否已解析。 */
    private boolean productReferenceResolved;

    /** 备注。 */
    private String remark;

    /** 创建时间。开启 ignoreJpaManaged 后应保持服务端预设值。 */
    private LocalDateTime createTime;

    /** 参数中未匹配到实体字段的名称。 */
    private List<String> unknownFields;

    /** 发生过类型转换或关联解析的参数字段名。 */
    private List<String> convertedFields;
}
