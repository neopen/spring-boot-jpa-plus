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
package io.github.neopen.demo.controller;

import io.github.neopen.demo.bean.entity.ArchiveFile;
import io.github.neopen.demo.bean.entity.ArchiveFolder;
import io.github.neopen.demo.service.LogicDeleteCascadeService;
import io.github.neopen.extension.annotation.SysControllerLog;
import io.github.neopen.extension.response.JsonResult;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 逻辑删除级联示例接口。
 *
 * <p>演示归档目录逻辑删除时级联标记目录下的文件。</p>
 *
 * @author neopen
 * @see <a href="https://github.com/neopen/spring-boot-jpa-plus">GitHub 源码</a>
 * @see <a href="https://jpa.helpenx.com">官网</a>
 */
@RestController
@RequestMapping("/feature/cascade")
public class LogicDeleteCascadeController {

    /** 级联示例服务。 */
    private final LogicDeleteCascadeService logicDeleteCascadeService;

    /**
     * 创建示例控制器。
     *
     * @param logicDeleteCascadeService 级联示例服务
     */
    public LogicDeleteCascadeController(
            LogicDeleteCascadeService logicDeleteCascadeService
    ) {
        this.logicDeleteCascadeService = logicDeleteCascadeService;
    }

    /**
     * 新增归档目录。
     *
     * @param name 目录名称
     * @return 新增的目录
     */
    @ApiOperation("新增归档目录")
    @SysControllerLog("新增归档目录")
    @PostMapping("/folders")
    public JsonResult<ArchiveFolder> createFolder(@RequestParam String name) {
        return JsonResult.getSucc(logicDeleteCascadeService.createFolder(name));
    }

    /**
     * 在目录下新增文件。
     *
     * @param folderId 目录主键
     * @param name     文件名
     * @return 新增的文件
     */
    @ApiOperation("新增归档文件")
    @PostMapping("/folders/{folderId}/files")
    public JsonResult<ArchiveFile> createFile(
            @PathVariable Long folderId,
            @RequestParam String name
    ) {
        return JsonResult.getSucc(
                logicDeleteCascadeService.createFile(folderId, name)
        );
    }

    /**
     * 逻辑删除目录并级联标记文件。
     *
     * @param id 目录主键
     * @return 目录受影响的记录数
     */
    @ApiOperation("逻辑删除目录并级联删除文件")
    @SysControllerLog("逻辑删除目录")
    @DeleteMapping("/folders/{id}")
    public JsonResult<Integer> removeFolder(@PathVariable Long id) {
        return JsonResult.getSucc(logicDeleteCascadeService.removeFolder(id));
    }

    /**
     * 查询未删除的目录。
     *
     * @return 目录列表
     */
    @ApiOperation("查询未删除的目录")
    @GetMapping("/folders")
    public JsonResult<List<ArchiveFolder>> listFolders() {
        return JsonResult.getSuccs(logicDeleteCascadeService.listFolders());
    }

    /**
     * 查询未删除的文件。
     *
     * @return 文件列表
     */
    @ApiOperation("查询未删除的文件")
    @GetMapping("/files")
    public JsonResult<List<ArchiveFile>> listFiles() {
        return JsonResult.getSuccs(logicDeleteCascadeService.listFiles());
    }
}
