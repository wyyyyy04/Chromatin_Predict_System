package com.chromatin.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.chromatin.domain.CpModel;
import com.chromatin.service.ICpModelService;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;

/**
 * 预测模型
 */
@RestController
@RequestMapping("/chromatin/model")
public class CpModelController extends BaseController
{
    @Autowired
    private ICpModelService modelService;

    /**
     * 查询可用模型列表（正常状态）
     */
    @PreAuthorize("@ss.hasPermi('chromatin:task:list')")
    @GetMapping("/list")
    public AjaxResult list(CpModel model)
    {
        model.setStatus("0");
        return success(modelService.selectModelList(model));
    }
}
