package com.picture.picturebacked.controller;

import com.picture.picturebacked.annotation.AuthCheck;
import com.picture.picturebacked.common.BaseResponse;
import com.picture.picturebacked.common.ResultUtils;
import com.picture.picturebacked.constant.UserConstant;
import com.picture.picturebacked.exception.BusinessException;
import com.picture.picturebacked.exception.ErrorCode;
import com.picture.picturebacked.exception.ThrowUtils;
import com.picture.picturebacked.model.dto.pictrue.PictureGenerationRequest;
import com.picture.picturebacked.model.entity.Picture;
import com.picture.picturebacked.model.entity.User;
import com.picture.picturebacked.model.vo.picture.PictureVO;
import com.picture.picturebacked.service.AiPictureService;
import com.picture.picturebacked.service.PictureService;
import com.picture.picturebacked.service.UserService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;

@RestController
@RequestMapping("ai/picture")
@Api(value = "AI图片接口")
@Slf4j
public class AiPictureController {

    @Resource
    private AiPictureService aiPictureService;
    @Resource
    private UserService userService;
    @Resource
    private PictureService pictureService;

    /**
     * ai生成图片
     */
    @ApiOperation(value = "ai生成图片")
    @PostMapping("generation")
    public BaseResponse<PictureVO> generationPicture(@RequestBody PictureGenerationRequest pictureGenerationRequest, HttpServletRequest request) {
        User loginUser = userService.getLoginUser(request);
        if (loginUser == null) {
            throw new BusinessException(ErrorCode.NOT_LOGIN_ERROR);
        }
        PictureVO pictureVO = aiPictureService.generationPicture(pictureGenerationRequest, loginUser);
        if (pictureVO == null) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR,  "生成图片失败");
        }
        return ResultUtils.success(pictureVO);
    }

    /**
     * 根据id获取图片
     */
    @ApiOperation("根据id获取图片")
    @PostMapping("/get")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    public BaseResponse<Picture> getAiPictureById(long id) {
        ThrowUtils.throwIf(id <= 0, ErrorCode.PARAMS_ERROR);
        Picture picture = pictureService.getById(id);
        ThrowUtils.throwIf(picture == null, ErrorCode.NOT_FOUND_ERROR);
        return ResultUtils.success(picture);
    }
}
