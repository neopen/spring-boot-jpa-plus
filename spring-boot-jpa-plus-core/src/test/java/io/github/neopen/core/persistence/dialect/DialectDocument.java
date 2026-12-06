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
package io.github.neopen.core.persistence.dialect;

import io.github.neopen.core.persistence.logicdelete.LogicDelete;
import io.github.neopen.core.persistence.tenant.TenantId;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * 方言集成测试实体。
 *
 * <p>同时声明逻辑删除、租户与部门字段，用于验证 MySQL / PostgreSQL
 * 下的过滤、批量写入与流式查询。</p>
 */
@Entity
@Table(name = "dialect_document")
public class DialectDocument {

    /** 主键。 */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 业务键。 */
    @Column(name = "doc_no", nullable = false, unique = true)
    private String docNo;

    /** 租户。 */
    @TenantId
    @Column(name = "tenant_id")
    private String tenantId;

    /** 部门，用于数据权限过滤。 */
    @Column(name = "dept_id")
    private Long deptId;

    /** 状态。 */
    @Column(name = "status")
    private String status;

    /** 逻辑删除标记。 */
    @LogicDelete
    @Column(name = "deleted", nullable = false)
    private Boolean deleted = Boolean.FALSE;

    /** JPA 需要无参构造器。 */
    public DialectDocument() {
    }

    /**
     * 创建测试实体。
     *
     * @param docNo    业务键
     * @param tenantId 租户
     * @param deptId   部门
     * @param status   状态
     * @param deleted  是否已删除
     */
    public DialectDocument(
            String docNo,
            String tenantId,
            Long deptId,
            String status,
            Boolean deleted
    ) {
        this.docNo = docNo;
        this.tenantId = tenantId;
        this.deptId = deptId;
        this.status = status;
        this.deleted = deleted;
    }

    /**
     * 获取主键。
     *
     * @return 主键
     */
    public Long getId() {
        return id;
    }

    /**
     * 获取业务键。
     *
     * @return 业务键
     */
    public String getDocNo() {
        return docNo;
    }

    /**
     * 获取租户。
     *
     * @return 租户
     */
    public String getTenantId() {
        return tenantId;
    }

    /**
     * 获取部门。
     *
     * @return 部门
     */
    public Long getDeptId() {
        return deptId;
    }

    /**
     * 获取状态。
     *
     * @return 状态
     */
    public String getStatus() {
        return status;
    }

    /**
     * 获取逻辑删除标记。
     *
     * @return 逻辑删除标记
     */
    public Boolean getDeleted() {
        return deleted;
    }
}
