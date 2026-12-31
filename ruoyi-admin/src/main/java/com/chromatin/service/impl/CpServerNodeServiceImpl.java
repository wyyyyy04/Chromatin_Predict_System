package com.chromatin.service.impl;

import java.util.Arrays;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.chromatin.domain.CpServerNode;
import com.chromatin.mapper.CpServerNodeMapper;
import com.chromatin.service.ICpServerNodeService;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.common.utils.StringUtils;

/**
 * 服务器节点 服务层实现
 */
@Service
public class CpServerNodeServiceImpl implements ICpServerNodeService
{
    private static final List<String> ALLOWED_STATUS = Arrays.asList(
            CpServerNode.STATUS_ACTIVE, CpServerNode.STATUS_BUSY, CpServerNode.STATUS_MAINTENANCE);

    @Autowired
    private CpServerNodeMapper nodeMapper;

    @Override
    public List<CpServerNode> selectNodeList(CpServerNode node)
    {
        return nodeMapper.selectNodeList(node);
    }

    @Override
    public CpServerNode updateNodeStatus(Long nodeId, String status)
    {
        if (nodeId == null)
        {
            throw new ServiceException("节点ID不能为空");
        }
        if (StringUtils.isEmpty(status) || !ALLOWED_STATUS.contains(status))
        {
            throw new ServiceException("节点状态不合法，仅支持 活跃 / 繁忙 / 停止维护");
        }
        CpServerNode node = nodeMapper.selectNodeById(nodeId);
        if (node == null)
        {
            throw new ServiceException("服务器节点不存在");
        }
        CpServerNode update = new CpServerNode();
        update.setNodeId(nodeId);
        update.setStatus(status);
        update.setUpdateBy(SecurityUtils.getUsername());
        nodeMapper.updateNodeStatus(update);
        return nodeMapper.selectNodeById(nodeId);
    }
}
