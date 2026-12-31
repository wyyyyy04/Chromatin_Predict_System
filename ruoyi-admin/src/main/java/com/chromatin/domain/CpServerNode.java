package com.chromatin.domain;

import java.util.ArrayList;
import java.util.List;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * 服务器节点 cp_server_node
 */
public class CpServerNode extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 状态：活跃 */
    public static final String STATUS_ACTIVE = "0";

    /** 状态：繁忙 */
    public static final String STATUS_BUSY = "1";

    /** 状态：停止维护 */
    public static final String STATUS_MAINTENANCE = "2";

    /** 节点ID */
    private Long nodeId;

    /** 节点名称 */
    private String nodeName;

    /** 节点地址 */
    private String nodeAddress;

    /** 状态（0活跃 1繁忙 2停止维护） */
    private String status;

    /** GPU 占用（%） */
    private Integer gpuUsage;

    /** 显存占用说明 */
    private String memoryUsage;

    /** 显示顺序 */
    private Integer orderNum;

    /** 节点部署的模型列表（一个节点可部署多个模型） */
    private List<CpModel> models = new ArrayList<CpModel>();

    public Long getNodeId()
    {
        return nodeId;
    }

    public void setNodeId(Long nodeId)
    {
        this.nodeId = nodeId;
    }

    public String getNodeName()
    {
        return nodeName;
    }

    public void setNodeName(String nodeName)
    {
        this.nodeName = nodeName;
    }

    public String getNodeAddress()
    {
        return nodeAddress;
    }

    public void setNodeAddress(String nodeAddress)
    {
        this.nodeAddress = nodeAddress;
    }

    public String getStatus()
    {
        return status;
    }

    public void setStatus(String status)
    {
        this.status = status;
    }

    public Integer getGpuUsage()
    {
        return gpuUsage;
    }

    public void setGpuUsage(Integer gpuUsage)
    {
        this.gpuUsage = gpuUsage;
    }

    public String getMemoryUsage()
    {
        return memoryUsage;
    }

    public void setMemoryUsage(String memoryUsage)
    {
        this.memoryUsage = memoryUsage;
    }

    public Integer getOrderNum()
    {
        return orderNum;
    }

    public void setOrderNum(Integer orderNum)
    {
        this.orderNum = orderNum;
    }

    public List<CpModel> getModels()
    {
        return models;
    }

    public void setModels(List<CpModel> models)
    {
        this.models = models;
    }
}
