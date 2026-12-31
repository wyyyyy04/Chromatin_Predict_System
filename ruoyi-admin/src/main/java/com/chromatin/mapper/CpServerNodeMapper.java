package com.chromatin.mapper;

import java.util.List;
import com.chromatin.domain.CpModel;
import com.chromatin.domain.CpServerNode;

/**
 * 服务器节点 Mapper
 */
public interface CpServerNodeMapper
{
    /**
     * 查询节点列表
     */
    public List<CpServerNode> selectNodeList(CpServerNode node);

    /**
     * 根据节点ID查询节点
     */
    public CpServerNode selectNodeById(Long nodeId);

    /**
     * 更新节点状态
     */
    public int updateNodeStatus(CpServerNode node);

    /**
     * 查询节点上部署的模型列表（cp_model_node 关联）
     */
    public List<CpModel> selectModelsByNodeId(Long nodeId);
}
