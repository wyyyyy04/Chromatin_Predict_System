package com.chromatin.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.chromatin.domain.CpServerNode;
import com.chromatin.service.ICpServerNodeService;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.enums.BusinessType;

/**
 * 服务器节点
 */
@RestController
@RequestMapping("/chromatin/node")
public class CpServerNodeController extends BaseController
{
    @Autowired
    private ICpServerNodeService nodeService;

    /**
     * 查询服务器节点列表（含各节点部署的模型）
     */
    @PreAuthorize("@ss.hasPermi('chromatin:node:list')")
    @GetMapping("/list")
    public AjaxResult list(CpServerNode node)
    {
        return success(nodeService.selectNodeList(node));
    }

    /**
     * 管理员修改节点状态（0活跃 1繁忙 2停止维护）
     */
    @PreAuthorize("@ss.hasRole('admin')")
    @Log(title = "服务器节点", businessType = BusinessType.UPDATE)
    @PutMapping("/status")
    public AjaxResult updateStatus(@RequestBody CpServerNode node)
    {
        return success(nodeService.updateNodeStatus(node.getNodeId(), node.getStatus()));
    }
}
