package com.chromatin.domain;

import java.math.BigDecimal;

/**
 * 预测任务统计结果（Dashboard）
 */
public class CpTaskStats
{
    /** 任务数量 */
    private Long taskCount;

    /** 平均 ACC */
    private BigDecimal avgAcc;

    /** 平均 MCC */
    private BigDecimal avgMcc;

    /** 平均 F1 */
    private BigDecimal avgF1;

    /** 平均 AUPRC */
    private BigDecimal avgAuprc;

    public Long getTaskCount()
    {
        return taskCount;
    }

    public void setTaskCount(Long taskCount)
    {
        this.taskCount = taskCount;
    }

    public BigDecimal getAvgAcc()
    {
        return avgAcc;
    }

    public void setAvgAcc(BigDecimal avgAcc)
    {
        this.avgAcc = avgAcc;
    }

    public BigDecimal getAvgMcc()
    {
        return avgMcc;
    }

    public void setAvgMcc(BigDecimal avgMcc)
    {
        this.avgMcc = avgMcc;
    }

    public BigDecimal getAvgF1()
    {
        return avgF1;
    }

    public void setAvgF1(BigDecimal avgF1)
    {
        this.avgF1 = avgF1;
    }

    public BigDecimal getAvgAuprc()
    {
        return avgAuprc;
    }

    public void setAvgAuprc(BigDecimal avgAuprc)
    {
        this.avgAuprc = avgAuprc;
    }
}
