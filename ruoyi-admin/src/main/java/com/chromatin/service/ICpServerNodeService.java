package com.chromatin.service;

import java.util.List;
import com.chromatin.domain.CpServerNode;

/**
 * 服务器节点 服务层
 */
public interface ICpServerNodeService
{
    /**
     * 查询节点列表
     */
    public List<CpServerNode> selectNodeList(CpServerNode node);

    /**
     * 修改节点状态（0活跃 1繁忙 2停止维护）
     */
    public CpServerNode updateNodeStatus(Long nodeId, String status);
}
