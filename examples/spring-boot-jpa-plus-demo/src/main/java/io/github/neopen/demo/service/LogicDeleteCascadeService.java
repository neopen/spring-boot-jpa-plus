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
package io.github.neopen.demo.service;

import io.github.neopen.core.persistence.logicdelete.LogicDeletes;
import io.github.neopen.core.persistence.spec.JpaPlusSpecExecutor;
import io.github.neopen.demo.bean.entity.ArchiveFile;
import io.github.neopen.demo.bean.entity.ArchiveFolder;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 逻辑删除级联示例服务。
 *
 * <p>演示父实体逻辑删除时按关联同步标记子实体，以及恢复操作
 * 不会自动恢复子实体。</p>
 *
 * @author neopen
 * @see <a href="https://github.com/neopen/spring-boot-jpa-plus">GitHub 源码</a>
 * @see <a href="https://jpa.helpenx.com">官网</a>
 */
@Service
public class LogicDeleteCascadeService {

    /** 实体管理器。 */
    private final EntityManager entityManager;

    /**
     * 创建示例服务。
     *
     * @param entityManager 实体管理器
     */
    public LogicDeleteCascadeService(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    /**
     * 新增归档目录。
     *
     * @param name 目录名称
     * @return 新增的目录
     */
    @Transactional
    public ArchiveFolder createFolder(String name) {
        ArchiveFolder folder = new ArchiveFolder();
        folder.setName(name);

        entityManager.persist(folder);
        entityManager.flush();

        return folder;
    }

    /**
     * 在目录下新增文件。
     *
     * @param folderId 目录主键
     * @param name     文件名
     * @return 新增的文件
     */
    @Transactional
    public ArchiveFile createFile(Long folderId, String name) {
        ArchiveFile file = new ArchiveFile();
        file.setName(name);
        file.setFolder(entityManager.getReference(
                ArchiveFolder.class,
                folderId
        ));

        entityManager.persist(file);
        entityManager.flush();

        return file;
    }

    /**
     * 逻辑删除目录，并级联标记目录下的文件。
     *
     * @param id 目录主键
     * @return 目录受影响的记录数
     */
    @Transactional
    public int removeFolder(Long id) {
        int affected = LogicDeletes.deleteById(
                entityManager,
                ArchiveFolder.class,
                id
        );
        entityManager.flush();

        return affected;
    }

    /**
     * 恢复逻辑删除的目录与文件。
     *
     * @param id 目录主键
     * @return 目录受影响的记录数
     */
    @Transactional
    public int restoreFolder(Long id) {
        int affected = LogicDeletes.restoreById(
                entityManager,
                ArchiveFolder.class,
                id
        );
        entityManager.flush();

        return affected;
    }

    /**
     * 恢复逻辑删除的文件。
     *
     * @param id 文件主键
     * @return 文件受影响的记录数
     */
    @Transactional
    public int restoreFile(Long id) {
        int affected = LogicDeletes.restoreById(
                entityManager,
                ArchiveFile.class,
                id
        );
        entityManager.flush();

        return affected;
    }

    /**
     * 查询未删除的目录。
     *
     * @return 目录列表
     */
    @Transactional(readOnly = true)
    public List<ArchiveFolder> listFolders() {
        return JpaPlusSpecExecutor.of(entityManager, ArchiveFolder.class)
                .findAll(null);
    }

    /**
     * 查询未删除的文件。
     *
     * @return 文件列表
     */
    @Transactional(readOnly = true)
    public List<ArchiveFile> listFiles() {
        return JpaPlusSpecExecutor.of(entityManager, ArchiveFile.class)
                .findAll(null);
    }
}
