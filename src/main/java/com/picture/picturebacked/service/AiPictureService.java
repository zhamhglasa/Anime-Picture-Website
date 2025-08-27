package com.picture.picturebacked.service;

import com.picture.picturebacked.model.dto.pictrue.PictureGenerationRequest;
import com.picture.picturebacked.model.entity.User;
import com.picture.picturebacked.model.vo.picture.PictureVO;

public interface AiPictureService {

    /**
     * 生成图片
     * @param pictureGenerationRequest 输入的提示词
     * @return
     */
    PictureVO generationPicture(PictureGenerationRequest pictureGenerationRequest, User loginUser);

    /**
     * 查询图片
     * @param pictureGenerationRequest 输入的提示词
     * @return
     */
    PictureVO queryPicture(PictureGenerationRequest pictureGenerationRequest, User loginUser);
}
