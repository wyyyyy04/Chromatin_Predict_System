package com.chromatin.mapper;

import java.math.BigDecimal;
import java.util.List;
import org.apache.ibatis.annotations.Param;
import com.chromatin.domain.CpPredictTask;
import com.chromatin.domain.CpTaskStats;

/**
 * 预测任务 Mapper
 */
public interface CpPredictTaskMapper
{
    /**
     * 查询任务列表
     */
    public List<CpPredictTask> selectTaskList(CpPredictTask task);

    /**
     * 根据任务ID查询任务
     */
    public CpPredictTask selectTaskById(String taskId);

    /**
     * 任务ID是否存在
     */
    public int countTaskById(String taskId);

    /**
     * 新增任务
     */
    public int insertTask(CpPredictTask task);

    /**
     * 编辑任务（名称、模型）
     */
    public int updateTask(CpPredictTask task);

    /**
     * 任务开始执行：置为进行中并清空上次结果
     */
    public int startTask(@Param("taskId") String taskId, @Param("updateBy") String updateBy);

    /**
     * 任务执行完成（仅处理仍处于进行中的任务）
     */
    public int finishTask(@Param("taskId") String taskId,
            @Param("acc") BigDecimal acc,
            @Param("mcc") BigDecimal mcc,
            @Param("f1") BigDecimal f1,
            @Param("auprc") BigDecimal auprc,
            @Param("updateBy") String updateBy);

    /**
     * 更新任务状态
     */
    public int updateTaskStatus(@Param("taskId") String taskId,
            @Param("status") String status,
            @Param("updateBy") String updateBy);

    /**
     * 批量删除任务
     */
    public int deleteTaskByIds(@Param("taskIds") String[] taskIds);

    /**
     * 查询任务统计（Dashboard）
     */
    public CpTaskStats selectTaskStats(CpPredictTask query);
}
