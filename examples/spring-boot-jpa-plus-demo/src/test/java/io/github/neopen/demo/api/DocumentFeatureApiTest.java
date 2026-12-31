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
package io.github.neopen.demo.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 文档能力接口测试。
 *
 * <p>验证拦截器从请求头解析租户与部门上下文，并在请求结束后清理。</p>
 */
@Tag("api")
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class DocumentFeatureApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void contextHeadersShouldApplyTenantAndDeptFilters() throws Exception {
        String createBody = mockMvc.perform(post("/feature/documents")
                        .header("X-Demo-Tenant", "tenant-a")
                        .header("X-Demo-Dept", "10")
                        .param("docNo", "API-DOC-001")
                        .param("title", "api-doc")
                        .param("deptId", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.tenantId").value("tenant-a"))
                .andExpect(jsonPath("$.data.deptId").value(10))
                .andReturn()
                .getResponse()
                .getContentAsString();
        long docId = objectMapper.readTree(createBody).path("data").path("id").asLong();

        assertThat(listDocumentIds("tenant-a", "10")).contains(docId);
        assertThat(listDocumentIds("tenant-b", "10")).doesNotContain(docId);
        assertThat(listDocumentIds("tenant-a", "20")).doesNotContain(docId);
        assertThat(listDocumentIds(null, null)).doesNotContain(docId);
    }

    private List<Long> listDocumentIds(String tenant, String dept) throws Exception {
        MockHttpServletRequestBuilder request = get("/feature/documents");
        if (tenant != null) {
            request.header("X-Demo-Tenant", tenant);
        }
        if (dept != null) {
            request.header("X-Demo-Dept", dept);
        }

        String body = mockMvc.perform(request)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andReturn()
                .getResponse()
                .getContentAsString();

        List<Long> ids = new ArrayList<>();
        for (JsonNode node : objectMapper.readTree(body).path("data")) {
            ids.add(node.path("id").asLong());
        }
        return ids;
    }
}
