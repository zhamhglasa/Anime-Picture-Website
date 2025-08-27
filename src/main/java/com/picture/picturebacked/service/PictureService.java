package com.picture.picturebacked.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.picture.picturebacked.api.response.CreateOutPaintingTaskResponse;
import com.picture.picturebacked.model.dto.pictrue.*;
import com.picture.picturebacked.model.entity.Picture;
import com.picture.picturebacked.model.entity.User;
import com.picture.picturebacked.model.vo.picture.PictureVO;
import javax.servlet.http.HttpServletRequest;

/**
* @author zhang
* @description 针对表【picture(图片)】的数据库操作Service
* @createDate 2025-04-29 23:17:04
*/
public interface PictureService extends IService<Picture> {

    /**
     * 上传图片
     */
    PictureVO uploadPicture(UploadPictureRequest uploadPictureRequest, Object inputSource, User loginUser);


    /**
     * 将查询请求封装成queryWrapper对象
     */
    QueryWrapper<Picture> getQueryWrapper(PictureQueryRequest pictureQueryRequest);

    /**
     * 封装单个图片信息
     */
    PictureVO getPictureVO(Picture picture, HttpServletRequest request);

    /**
     * 分页获取图片封装
     */
    Page<PictureVO> getPictureVOPage(Page<Picture> picturePage, HttpServletRequest request);

    /**
     * 校验图片信息
     */
    void validPicture(Picture picture);

    /**
     * 审核图片
     */
    Boolean doReviewPicture(PictureReviewRequest pictureReviewRequest, User loginUser);

    /**
     * 补充审核参数
     */
    void fillReviewParam(Picture picture, User loginUser);

    /**
     * 批量上传图片
     */
    Integer uploadPictureByBatch(PictureUploadByBatchRequest pictureUploadByBatchRequest, User loginUser);

    /**
     * 分页获取图片(封装类)
     */
    Page<PictureVO> pageQueryPictureVO(PictureQueryRequest pictureQueryRequest, HttpServletRequest request);

    /**
     * 清除cos对象
     */
    void clearPictureFile(Picture oldPicture);

    /**
     * 删除图片
     */
    Boolean deletePicture(DeletePictureRequest deletePictureRequest, User loginUser);

    /**
     * 校验图片权限
     */
    void checkPictureAuth(Picture picture, User loginUser);

    /**
     * 编辑图片
     */
    Boolean editPicture(EditPictureRequest pictureEditRequest, HttpServletRequest request);

    /**
     * 批量修改图品信息
     */
    boolean editPictureByBatch(PictureEditByBatchRequest pictureEditByBatchRequest, User loginUser);

    /**
     * ai扩图
     */
    CreateOutPaintingTaskResponse createPictureOutPaintingTask(CreatePictureOutPaintingTaskRequest createPictureOutPaintingTaskRequest, User loginUser);
}
