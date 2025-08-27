package com.picture.picturebacked.model.vo.space;

import lombok.Data;

import java.io.Serializable;

@Data
public class SpaceUsingAnalyseResponse implements Serializable {

    /**
     * 已使用大小
     */
    private Long usedSize;

    /**
     * 总大小
     */
    private Long maxSize;

    /**
     * 空间大小占比
     */
    private Double sizeUsageRatio;

    /**
     * 空间图片数量
     */
    private Long usedCount;

    /**
     * 空间图片最大数量
     */
    private Long maxCount;

    /**
     * 图片数量占比
     */
    private Double countUsageRatio;
    private static final long serialVersionUID = 1L;
}
