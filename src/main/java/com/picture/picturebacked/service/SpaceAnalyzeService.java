package com.picture.picturebacked.service;

import com.picture.picturebacked.model.dto.space.analyze.*;
import com.picture.picturebacked.model.entity.Space;
import com.picture.picturebacked.model.entity.User;
import com.picture.picturebacked.model.vo.space.*;

import java.util.List;

public interface SpaceAnalyzeService {

    /**
     * 空间资源使用分析
     */
    SpaceUsingAnalyseResponse spaceUsingAnalyse(SpaceUsingAnalyseRequest request, User loginUser);

    /**
     * 空间资源分类分析
     */
    List<SpaceCategoryAnalyzeResponse> spaceCategoryAnalyze(SpaceCategoryAnalyzeRequest spaceCategoryAnalyzeRequest, User loginUser);


    /**
     * 空间资源标签分析
     */
    List<SpaceTagAnalyzeResponse> spaceTagAnalyze(SpaceTagAnalyzeRequest spaceTagAnalyzeRequest, User loginUser);

    /**
     * 空间资源大小分析
     */
    List<SpaceSizeAnalyzeResponse> spaceSizeAnalyze(SpaceSizeAnalyzeRequest spaceSizeAnalyzeRequest, User loginUser);

    /**
     * 获取空间用户使用情况
     */
    List<SpaceUserAnalyzeResponse> spaceUserAnalyze(SpaceUserAnalyzeRequest spaceUserAnalyzeRequest, User loginUser);

    /**
     * 获取空间使用排名
     */
    List<Space> getSpaceRankAnalyze(SpaceRankAnalyzeRequest spaceRankAnalyzeRequest, User loginUser);
}
