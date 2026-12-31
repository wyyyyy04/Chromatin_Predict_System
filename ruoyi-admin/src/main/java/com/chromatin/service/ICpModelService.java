package com.chromatin.service;

import java.util.List;
import com.chromatin.domain.CpModel;

/**
 * 预测模型 服务层
 */
public interface ICpModelService
{
    /**
     * 查询模型列表
     */
    public List<CpModel> selectModelList(CpModel model);

    /**
     * 根据模型ID查询模型
     */
    public CpModel selectModelById(Long modelId);
}
