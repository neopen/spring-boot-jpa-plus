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

import io.github.neopen.core.persistence.logicdelete.LogicDeletes;
import io.github.neopen.demo.bean.entity.ArchiveFile;
import io.github.neopen.demo.bean.entity.ArchiveFolder;
import io.github.neopen.demo.service.LogicDeleteCascadeService;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 逻辑删除级联示例集成测试。
 *
 * <p>验证真实 H2 数据库下按主键删除与按实体删除的级联效果，
 * 以及恢复操作不会自动恢复被级联删除的子记录。</p>
 */
@Tag("integration")
@SpringBootTest
@Transactional
class LogicDeleteCascadeIntegrationTest {

    /** 级联示例服务。 */
    @Autowired
    private LogicDeleteCascadeService logicDeleteCascadeService;

    /** 实体管理器。 */
    @Autowired
    private EntityManager entityManager;

    /**
     * 验证逻辑删除目录后文件同步标记删除。
     */
    @Test
    void shouldCascadeDeleteFilesWhenFolderRemoved() {
        ArchiveFolder folder = logicDeleteCascadeService.createFolder("资料");
        ArchiveFile file = logicDeleteCascadeService.createFile(
                folder.getId(),
                "说明.txt"
        );

        assertThat(logicDeleteCascadeService.listFiles()).hasSize(1);

        int affected = logicDeleteCascadeService.removeFolder(
                folder.getId()
        );

        assertThat(affected).isEqualTo(1);
        entityManager.clear();
        assertThat(logicDeleteCascadeService.listFolders()).isEmpty();
        assertThat(logicDeleteCascadeService.listFiles()).isEmpty();

        ArchiveFolder rawFolder = entityManager.find(
                ArchiveFolder.class,
                folder.getId()
        );
        ArchiveFile rawFile = entityManager.find(
                ArchiveFile.class,
                file.getId()
        );

        assertThat(rawFolder.getDeleted()).isTrue();
        assertThat(rawFile.getDeleted()).isTrue();
    }

    /**
     * 验证恢复目录不会自动恢复级联删除的文件。
     */
    @Test
    void shouldRestoreFolderWithoutRestoringCascadedFiles() {
        ArchiveFolder folder = logicDeleteCascadeService.createFolder("待恢复");
        ArchiveFile file = logicDeleteCascadeService.createFile(
                folder.getId(),
                "待恢复.txt"
        );

        logicDeleteCascadeService.removeFolder(folder.getId());
        entityManager.clear();

        assertThat(logicDeleteCascadeService.restoreFolder(folder.getId()))
                .isEqualTo(1);
        assertThat(logicDeleteCascadeService.listFolders()).hasSize(1);
        assertThat(logicDeleteCascadeService.listFiles()).isEmpty();

        assertThat(logicDeleteCascadeService.restoreFile(file.getId()))
                .isEqualTo(1);
        assertThat(logicDeleteCascadeService.listFiles()).hasSize(1);
    }

    /**
     * 验证通过实体列表删除时级联生效。
     */
    @Test
    void shouldCascadeWhenDeletingManagedEntities() {
        ArchiveFolder folder = logicDeleteCascadeService.createFolder("实体删除");
        ArchiveFile file = logicDeleteCascadeService.createFile(
                folder.getId(),
                "实体删除.txt"
        );

        entityManager.flush();
        entityManager.clear();

        ArchiveFolder managed = entityManager.find(
                ArchiveFolder.class,
                folder.getId()
        );

        int marked = LogicDeletes.deleteAll(
                entityManager,
                ArchiveFolder.class,
                List.of(managed)
        );
        entityManager.flush();
        entityManager.clear();

        assertThat(marked).isEqualTo(1);
        assertThat(entityManager.find(ArchiveFolder.class, folder.getId())
                .getDeleted()).isTrue();
        assertThat(entityManager.find(ArchiveFile.class, file.getId())
                .getDeleted()).isTrue();
        assertThat(logicDeleteCascadeService.listFiles()).isEmpty();
    }
}
