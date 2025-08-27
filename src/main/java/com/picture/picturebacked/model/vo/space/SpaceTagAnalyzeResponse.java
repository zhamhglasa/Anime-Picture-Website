package com.picture.picturebacked.model.vo.space;

import lombok.Data;

import java.io.Serializable;

@Data
public class SpaceTagAnalyzeResponse implements Serializable {
    /**
     * 标签名称
     */
    private String tagName;

    /**
     * 使用次数
     */
    private Long tagCount;

    private static final long serialVersionUID = 1L;
}
