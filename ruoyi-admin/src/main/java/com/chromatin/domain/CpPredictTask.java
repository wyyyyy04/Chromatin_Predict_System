package com.chromatin.domain;

import java.math.BigDecimal;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * 预测任务 cp_predict_task
 */
public class CpPredictTask extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 状态：待执行 */
    public static final String STATUS_PENDING = "0";

    /** 状态：进行中 */
    public static final String STATUS_RUNNING = "1";

    /** 状态：已完成 */
    public static final String STATUS_FINISHED = "2";

    /** 状态：已取消 */
    public static final String STATUS_CANCELED = "3";

    /** 任务ID（16位UUID，形如 abcd-ccdc-ju8a-bbde） */
    private String taskId;

    /** 任务名称 */
    private String taskName;

    /** 细胞系 */
    private String cellLine;

    /** 模型ID */
    private Long modelId;

    /** 模型名称快照 */
    private String modelName;

    /** 上传文件名 */
    private String fileName;

    /** 上传文件地址 */
    private String fileUrl;

    /** 任务状态（0待执行 1进行中 2已完成 3已取消） */
    private String status;

    /** 平均准确率 ACC */
    private BigDecimal acc;

    /** 马修斯相关系数 MCC */
    private BigDecimal mcc;

    /** F1 分数 */
    private BigDecimal f1;

    /** AUPRC */
    private BigDecimal auprc;

    public String getTaskId()
    {
        return taskId;
    }

    public void setTaskId(String taskId)
    {
        this.taskId = taskId;
    }

    public String getTaskName()
    {
        return taskName;
    }

    public void setTaskName(String taskName)
    {
        this.taskName = taskName;
    }

    public String getCellLine()
    {
        return cellLine;
    }

    public void setCellLine(String cellLine)
    {
        this.cellLine = cellLine;
    }

    public Long getModelId()
    {
        return modelId;
    }

    public void setModelId(Long modelId)
    {
        this.modelId = modelId;
    }

    public String getModelName()
    {
        return modelName;
    }

    public void setModelName(String modelName)
    {
        this.modelName = modelName;
    }

    public String getFileName()
    {
        return fileName;
    }

    public void setFileName(String fileName)
    {
        this.fileName = fileName;
    }

    public String getFileUrl()
    {
        return fileUrl;
    }

    public void setFileUrl(String fileUrl)
    {
        this.fileUrl = fileUrl;
    }

    public String getStatus()
    {
        return status;
    }

    public void setStatus(String status)
    {
        this.status = status;
    }

    public BigDecimal getAcc()
    {
        return acc;
    }

    public void setAcc(BigDecimal acc)
    {
        this.acc = acc;
    }

    public BigDecimal getMcc()
    {
        return mcc;
    }

    public void setMcc(BigDecimal mcc)
    {
        this.mcc = mcc;
    }

    public BigDecimal getF1()
    {
        return f1;
    }

    public void setF1(BigDecimal f1)
    {
        this.f1 = f1;
    }

    public BigDecimal getAuprc()
    {
        return auprc;
    }

    public void setAuprc(BigDecimal auprc)
    {
        this.auprc = auprc;
    }
}
