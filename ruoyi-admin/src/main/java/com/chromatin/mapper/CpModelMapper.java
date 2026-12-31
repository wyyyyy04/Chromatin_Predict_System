package com.chromatin.mapper;

import java.util.List;
import com.chromatin.domain.CpModel;

/**
 * 预测模型 Mapper
 */
public interface CpModelMapper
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
