package com.chromatin.service.impl;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.chromatin.domain.CpModel;
import com.chromatin.mapper.CpModelMapper;
import com.chromatin.service.ICpModelService;

/**
 * 预测模型 服务层实现
 */
@Service
public class CpModelServiceImpl implements ICpModelService
{
    @Autowired
    private CpModelMapper modelMapper;

    @Override
    public List<CpModel> selectModelList(CpModel model)
    {
        return modelMapper.selectModelList(model);
    }

    @Override
    public CpModel selectModelById(Long modelId)
    {
        return modelMapper.selectModelById(modelId);
    }
}
