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
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 逻辑删除级联接口测试。
 *
 * <p>验证目录与文件接口的 JSON 序列化无循环引用，且级联逻辑删除后
 * 列表接口不再返回已删除数据。</p>
 */
@Tag("api")
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class LogicDeleteCascadeApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void cascadeEndpointsShouldSerializeAndDeleteWithoutCycle() throws Exception {
        String folderBody = mockMvc.perform(post("/feature/cascade/folders")
                        .param("name", "接口测试目录"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.name").value("接口测试目录"))
                .andReturn()
                .getResponse()
                .getContentAsString();
        long folderId = objectMapper.readTree(folderBody).path("data").path("id").asLong();

        String fileBody = mockMvc.perform(post("/feature/cascade/folders/" + folderId + "/files")
                        .param("name", "接口测试文件.txt"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.name").value("接口测试文件.txt"))
                .andExpect(jsonPath("$.data.folder").doesNotExist())
                .andReturn()
                .getResponse()
                .getContentAsString();
        long fileId = objectMapper.readTree(fileBody).path("data").path("id").asLong();

        String filesBody = mockMvc.perform(get("/feature/cascade/files"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andReturn()
                .getResponse()
                .getContentAsString();
        JsonNode files = objectMapper.readTree(filesBody).path("data");
        assertThat(files.isArray()).isTrue();
        assertThat(files).anyMatch(node -> node.path("id").asLong() == fileId
                && "接口测试文件.txt".equals(node.path("name").asText())
                && node.path("folder").isMissingNode());

        mockMvc.perform(delete("/feature/cascade/folders/" + folderId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data").value(1));

        String foldersAfterBody = mockMvc.perform(get("/feature/cascade/folders"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        JsonNode foldersAfter = objectMapper.readTree(foldersAfterBody).path("data");
        assertThat(foldersAfter).noneMatch(node -> node.path("id").asLong() == folderId);

        String filesAfterBody = mockMvc.perform(get("/feature/cascade/files"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        JsonNode filesAfter = objectMapper.readTree(filesAfterBody).path("data");
        assertThat(filesAfter).noneMatch(node -> node.path("id").asLong() == fileId);
    }
}
