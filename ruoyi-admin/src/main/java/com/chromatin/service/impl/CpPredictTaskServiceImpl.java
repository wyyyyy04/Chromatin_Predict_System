package com.chromatin.service.impl;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.TimerTask;
import java.util.concurrent.ThreadLocalRandom;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.chromatin.domain.CpModel;
import com.chromatin.domain.CpPredictTask;
import com.chromatin.domain.CpTaskStats;
import com.chromatin.mapper.CpModelMapper;
import com.chromatin.mapper.CpPredictTaskMapper;
import com.chromatin.service.ICpPredictTaskService;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.framework.manager.AsyncManager;

/**
 * 预测任务 服务层实现
 */
@Service
public class CpPredictTaskServiceImpl implements ICpPredictTaskService
{
    private static final Logger log = LoggerFactory.getLogger(CpPredictTaskServiceImpl.class);

    private static final String ID_ALPHABET = "abcdefghijklmnopqrstuvwxyz0123456789";

    private static final SecureRandom ID_RANDOM = new SecureRandom();

    @Autowired
    private CpPredictTaskMapper taskMapper;

    @Autowired
    private CpModelMapper modelMapper;

    @Override
    public List<CpPredictTask> selectTaskList(CpPredictTask task)
    {
        if (!SecurityUtils.isAdmin())
        {
            task.setCreateBy(SecurityUtils.getUsername());
        }
        return taskMapper.selectTaskList(task);
    }

    @Override
    public CpPredictTask selectTaskById(String taskId)
    {
        return getOwnedTask(taskId);
    }

    @Override
    public String generateTaskId()
    {
        for (int attempt = 0; attempt < 10; attempt++)
        {
            StringBuilder builder = new StringBuilder(19);
            for (int i = 0; i < 16; i++)
            {
                if (i > 0 && i % 4 == 0)
                {
                    builder.append('-');
                }
                builder.append(ID_ALPHABET.charAt(ID_RANDOM.nextInt(ID_ALPHABET.length())));
            }
            String taskId = builder.toString();
            if (taskMapper.countTaskById(taskId) == 0)
            {
                return taskId;
            }
        }
        throw new ServiceException("生成任务ID失败，请重试");
    }

    @Override
    public CpPredictTask insertTask(CpPredictTask task)
    {
        if (task == null)
        {
            throw new ServiceException("任务信息不能为空");
        }
        String username = SecurityUtils.getUsername();
        if (StringUtils.isEmpty(task.getTaskId()))
        {
            task.setTaskId(generateTaskId());
        }
        // 使用任务UUID做幂等：重复提交同一任务ID时直接返回已创建的任务
        CpPredictTask existing = taskMapper.selectTaskById(task.getTaskId());
        if (existing != null)
        {
            if (!SecurityUtils.isAdmin() && !username.equals(existing.getCreateBy()))
            {
                throw new ServiceException("任务ID已存在");
            }
            return existing;
        }
        if (StringUtils.isEmpty(task.getCellLine()))
        {
            throw new ServiceException("请选择细胞系");
        }
        validateFile(task);
        CpModel model = resolveModel(task.getModelId());
        task.setModelId(model.getModelId());
        task.setModelName(model.getModelName());
        if (StringUtils.isEmpty(task.getTaskName()))
        {
            task.setTaskName(task.getCellLine() + "-" + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE) + "预测任务");
        }
        else if (task.getTaskName().length() > 120)
        {
            throw new ServiceException("任务名称不能超过120个字符");
        }
        task.setStatus(CpPredictTask.STATUS_PENDING);
        task.setCreateBy(username);
        task.setAcc(null);
        task.setMcc(null);
        task.setF1(null);
        task.setAuprc(null);
        taskMapper.insertTask(task);
        return taskMapper.selectTaskById(task.getTaskId());
    }

    @Override
    public CpPredictTask updateTask(CpPredictTask task)
    {
        if (task == null || StringUtils.isEmpty(task.getTaskId()))
        {
            throw new ServiceException("任务ID不能为空");
        }
        CpPredictTask current = getOwnedTask(task.getTaskId());
        if (CpPredictTask.STATUS_RUNNING.equals(current.getStatus()))
        {
            throw new ServiceException("进行中的任务不可编辑");
        }
        if (CpPredictTask.STATUS_CANCELED.equals(current.getStatus()))
        {
            throw new ServiceException("已取消的任务不可编辑");
        }
        CpPredictTask update = new CpPredictTask();
        update.setTaskId(current.getTaskId());
        update.setUpdateBy(SecurityUtils.getUsername());
        if (StringUtils.isNotEmpty(task.getTaskName()))
        {
            if (task.getTaskName().length() > 120)
            {
                throw new ServiceException("任务名称不能超过120个字符");
            }
            update.setTaskName(task.getTaskName());
        }
        if (task.getModelId() != null)
        {
            CpModel model = resolveModel(task.getModelId());
            update.setModelId(model.getModelId());
            update.setModelName(model.getModelName());
        }
        taskMapper.updateTask(update);
        return taskMapper.selectTaskById(current.getTaskId());
    }

    @Override
    public int executeTask(String taskId)
    {
        CpPredictTask task = getOwnedTask(taskId);
        if (!CpPredictTask.STATUS_PENDING.equals(task.getStatus())
                && !CpPredictTask.STATUS_FINISHED.equals(task.getStatus()))
        {
            throw new ServiceException("仅待执行或已完成的任务可以执行");
        }
        String username = SecurityUtils.getUsername();
        taskMapper.startTask(taskId, username);
        final String operator = username;
        AsyncManager.me().execute(new TimerTask()
        {
            @Override
            public void run()
            {
                completeMockTask(taskId, operator);
            }
        });
        return 1;
    }

    @Override
    public int cancelTask(String taskId)
    {
        CpPredictTask task = getOwnedTask(taskId);
        if (!CpPredictTask.STATUS_RUNNING.equals(task.getStatus()))
        {
            throw new ServiceException("仅进行中的任务可以终止");
        }
        return taskMapper.updateTaskStatus(taskId, CpPredictTask.STATUS_CANCELED, SecurityUtils.getUsername());
    }

    @Override
    public int deleteTasks(String[] taskIds)
    {
        if (taskIds == null || taskIds.length == 0)
        {
            return 0;
        }
        for (String taskId : taskIds)
        {
            CpPredictTask task = getOwnedTask(taskId);
            if (CpPredictTask.STATUS_RUNNING.equals(task.getStatus()))
            {
                throw new ServiceException("进行中的任务不可删除，请先终止任务");
            }
        }
        return taskMapper.deleteTaskByIds(taskIds);
    }

    @Override
    public CpTaskStats selectTaskStats(CpPredictTask query)
    {
        CpTaskStats stats = taskMapper.selectTaskStats(query);
        if (stats == null)
        {
            stats = new CpTaskStats();
            stats.setTaskCount(0L);
        }
        return stats;
    }

    /**
     * MVP 任务执行模拟：等待 10~20 秒后写入模拟指标并置为已完成。
     * 数值使用固定基准值 + 随机波动生成：
     * ACC 0.87~0.92，MCC 0.71~0.79，F1 0.86~0.90，AUPRC 0.90~0.97。
     * TODO 接入真实模型推理服务（按 cp_model.model_path 加载模型执行推理），替换此模拟逻辑。
     */
    private void completeMockTask(String taskId, String operator)
    {
        try
        {
            int seconds = 10 + ThreadLocalRandom.current().nextInt(11);
            Thread.sleep(seconds * 1000L);
            BigDecimal acc = randomMetric(0.895, 0.025);
            BigDecimal mcc = randomMetric(0.75, 0.04);
            BigDecimal f1 = randomMetric(0.88, 0.02);
            BigDecimal auprc = randomMetric(0.935, 0.035);
            taskMapper.finishTask(taskId, acc, mcc, f1, auprc, StringUtils.isEmpty(operator) ? "system" : operator);
        }
        catch (InterruptedException e)
        {
            Thread.currentThread().interrupt();
        }
        catch (Exception e)
        {
            log.error("模拟任务执行失败，taskId={}", taskId, e);
        }
    }

    /**
     * 固定基准值 ± 随机波动
     */
    private BigDecimal randomMetric(double base, double delta)
    {
        double value = base + (ThreadLocalRandom.current().nextDouble() * 2 - 1) * delta;
        return BigDecimal.valueOf(value).setScale(4, RoundingMode.HALF_UP);
    }

    private CpModel resolveModel(Long modelId)
    {
        if (modelId == null)
        {
            throw new ServiceException("请选择预测模型");
        }
        CpModel model = modelMapper.selectModelById(modelId);
        if (model == null || !"0".equals(model.getStatus()))
        {
            throw new ServiceException("预测模型不存在或已停用");
        }
        return model;
    }

    private void validateFile(CpPredictTask task)
    {
        if (StringUtils.isEmpty(task.getFileUrl()))
        {
            throw new ServiceException("请上传 FASTA 文件");
        }
        String fileName = StringUtils.isNotEmpty(task.getFileName()) ? task.getFileName() : task.getFileUrl();
        String lower = fileName.toLowerCase();
        if (!lower.endsWith(".fasta") && !lower.endsWith(".fa"))
        {
            throw new ServiceException("需要 FASTA 格式的文件（.fasta / .fa）");
        }
    }

    private CpPredictTask getOwnedTask(String taskId)
    {
        if (StringUtils.isEmpty(taskId))
        {
            throw new ServiceException("任务ID不能为空");
        }
        CpPredictTask task = taskMapper.selectTaskById(taskId);
        if (task == null)
        {
            throw new ServiceException("预测任务不存在");
        }
        if (!SecurityUtils.isAdmin() && !SecurityUtils.getUsername().equals(task.getCreateBy()))
        {
            throw new ServiceException("无权操作该任务");
        }
        return task;
    }
}
