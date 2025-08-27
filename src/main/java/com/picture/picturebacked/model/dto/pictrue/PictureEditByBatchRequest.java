package com.picture.picturebacked.model.dto.pictrue;

import lombok.Data;

import java.util.List;

@Data
public class PictureEditByBatchRequest {

    /**
     * 图片id列表
     */
    private List<Long> pictureIdList;

    /**
     * 空间id
     */
    private Long spaceId;

    /**
     * 分类
     */
    private String category;

    /**
     * 标签
     */
    private List<String> tags;

    /**
     * 重命名规则
     */
    private String nameRule;
    private static final long serialVersionUID = 1L;
}
