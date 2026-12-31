package com.chromatin.controller;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.chromatin.domain.CpPredictTask;
import com.chromatin.service.ICpPredictTaskService;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;

/**
 * 预测任务
 */
@RestController
@RequestMapping("/chromatin/task")
public class CpPredictTaskController extends BaseController
{
    @Autowired
    private ICpPredictTaskService taskService;

    /**
     * 查询任务列表
     */
    @PreAuthorize("@ss.hasPermi('chromatin:task:list')")
    @GetMapping("/list")
    public TableDataInfo list(CpPredictTask task)
    {
        startPage();
        List<CpPredictTask> list = taskService.selectTaskList(task);
        return getDataTable(list);
    }

    /**
     * 获取新的任务UUID（16位，形如 abcd-ccdc-ju8a-bbde）
     */
    @PreAuthorize("@ss.hasPermi('chromatin:task:add')")
    @GetMapping("/uuid")
    public AjaxResult uuid()
    {
        return success(taskService.generateTaskId());
    }

    /**
     * 任务统计（Dashboard，仅管理员）
     */
    @PreAuthorize("@ss.hasRole('admin')")
    @GetMapping("/stats")
    public AjaxResult stats(CpPredictTask query)
    {
        return success(taskService.selectTaskStats(query));
    }

    /**
     * 查询任务详情
     */
    @PreAuthorize("@ss.hasPermi('chromatin:task:query')")
    @GetMapping("/{taskId}")
    public AjaxResult getInfo(@PathVariable String taskId)
    {
        return success(taskService.selectTaskById(taskId));
    }

    /**
     * 新增任务（按任务UUID幂等）
     */
    @PreAuthorize("@ss.hasPermi('chromatin:task:add')")
    @Log(title = "预测任务", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody CpPredictTask task)
    {
        task.setCreateBy(getUsername());
        return success(taskService.insertTask(task));
    }

    /**
     * 编辑任务（名称、模型）
     */
    @PreAuthorize("@ss.hasPermi('chromatin:task:edit')")
    @Log(title = "预测任务", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody CpPredictTask task)
    {
        task.setUpdateBy(getUsername());
        return success(taskService.updateTask(task));
    }

    /**
     * 执行任务
     */
    @PreAuthorize("@ss.hasPermi('chromatin:task:execute')")
    @Log(title = "预测任务", businessType = BusinessType.UPDATE)
    @PutMapping("/execute/{taskId}")
    public AjaxResult execute(@PathVariable String taskId)
    {
        return toAjax(taskService.executeTask(taskId));
    }

    /**
     * 终止进行中的任务
     */
    @PreAuthorize("@ss.hasPermi('chromatin:task:cancel')")
    @Log(title = "预测任务", businessType = BusinessType.UPDATE)
    @PutMapping("/cancel/{taskId}")
    public AjaxResult cancel(@PathVariable String taskId)
    {
        return toAjax(taskService.cancelTask(taskId));
    }

    /**
     * 删除任务
     */
    @PreAuthorize("@ss.hasPermi('chromatin:task:remove')")
    @Log(title = "预测任务", businessType = BusinessType.DELETE)
    @DeleteMapping("/{taskIds}")
    public AjaxResult remove(@PathVariable String[] taskIds)
    {
        return toAjax(taskService.deleteTasks(taskIds));
    }
}
