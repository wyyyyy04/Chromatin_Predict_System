package com.chromatin.service;

import java.util.List;
import com.chromatin.domain.CpPredictTask;
import com.chromatin.domain.CpTaskStats;

/**
 * 预测任务 服务层
 */
public interface ICpPredictTaskService
{
    /**
     * 查询任务列表（普通用户仅返回本人创建的任务）
     */
    public List<CpPredictTask> selectTaskList(CpPredictTask task);

    /**
     * 查询任务详情（校验数据权限）
     */
    public CpPredictTask selectTaskById(String taskId);

    /**
     * 生成16位任务UUID（形如 abcd-ccdc-ju8a-bbde）
     */
    public String generateTaskId();

    /**
     * 新增任务（按任务UUID幂等）
     */
    public CpPredictTask insertTask(CpPredictTask task);

    /**
     * 编辑任务（名称、模型）
     */
    public CpPredictTask updateTask(CpPredictTask task);

    /**
     * 执行任务
     */
    public int executeTask(String taskId);

    /**
     * 终止进行中的任务
     */
    public int cancelTask(String taskId);

    /**
     * 批量删除任务
     */
    public int deleteTasks(String[] taskIds);

    /**
     * 任务统计（Dashboard）
     */
    public CpTaskStats selectTaskStats(CpPredictTask query);
}
