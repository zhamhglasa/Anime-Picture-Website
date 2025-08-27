package com.picture.picturebacked.controller;

import com.picture.picturebacked.common.BaseResponse;
import com.picture.picturebacked.common.ResultUtils;
import com.picture.picturebacked.exception.BusinessException;
import com.picture.picturebacked.exception.ErrorCode;
import com.picture.picturebacked.model.dto.space.analyze.*;
import com.picture.picturebacked.model.entity.Space;
import com.picture.picturebacked.model.entity.User;
import com.picture.picturebacked.model.vo.space.*;
import com.picture.picturebacked.service.SpaceAnalyzeService;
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
import java.util.List;

@Slf4j
@RestController
@RequestMapping("/space/analyze")
@Api(tags = "空间分析接口")
public class SpaceAnalyzeController {

    @Resource
    private UserService userService;

    @Resource
    private SpaceAnalyzeService spaceAnalyzeService;

    @ApiOperation("空间使用情况分析")
    @PostMapping("/usage")
    public BaseResponse<SpaceUsingAnalyseResponse> getSpaceUsingAnalyse(
            @RequestBody SpaceUsingAnalyseRequest spaceUsingAnalyseRequest
            , HttpServletRequest request) {
        User loginUser = userService.getLoginUser(request);
        if (loginUser == null) {
            throw new BusinessException(ErrorCode.NOT_LOGIN_ERROR);
        }
        if (spaceUsingAnalyseRequest == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        SpaceUsingAnalyseResponse spaceUsingAnalyseResponse = spaceAnalyzeService.spaceUsingAnalyse(spaceUsingAnalyseRequest, loginUser);
        return ResultUtils.success(spaceUsingAnalyseResponse);
    }


    @PostMapping("/category")
    @ApiOperation("空间分类情况分析")
    public BaseResponse<List<SpaceCategoryAnalyzeResponse>> getSpaceCategoryAnalyze(
            @RequestBody SpaceCategoryAnalyzeRequest spaceCategoryAnalyzeRequest
            , HttpServletRequest request
    ) {
        User loginUser = userService.getLoginUser(request);
        if (spaceCategoryAnalyzeRequest == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        List<SpaceCategoryAnalyzeResponse> spaceCategoryAnalyzeResponses = spaceAnalyzeService.spaceCategoryAnalyze(spaceCategoryAnalyzeRequest, loginUser);
        return ResultUtils.success(spaceCategoryAnalyzeResponses);
    }

    @ApiOperation("空间标签情况分析")
    @PostMapping("/tag")
    public BaseResponse<List<SpaceTagAnalyzeResponse>> getSpaceTagAnalyze(
            @RequestBody SpaceTagAnalyzeRequest spaceTagAnalyzeRequest
            , HttpServletRequest request
    ) {
        User loginUser = userService.getLoginUser(request);
        if (spaceTagAnalyzeRequest == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        List<SpaceTagAnalyzeResponse> spaceTagAnalyzeResponses = spaceAnalyzeService.spaceTagAnalyze(spaceTagAnalyzeRequest, loginUser);
        return ResultUtils.success(spaceTagAnalyzeResponses);
    }

    @ApiOperation("空间大小情况分析")
    @PostMapping("/size")
    public BaseResponse<List<SpaceSizeAnalyzeResponse>> getSpaceSizeAnalyze(
            @RequestBody SpaceSizeAnalyzeRequest spaceSizeAnalyzeRequest
            , HttpServletRequest request
    ) {
        User loginUser = userService.getLoginUser(request);
        if (spaceSizeAnalyzeRequest == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        List<SpaceSizeAnalyzeResponse> spaceSizeAnalyzeResponses = spaceAnalyzeService.spaceSizeAnalyze(spaceSizeAnalyzeRequest, loginUser);
        return ResultUtils.success(spaceSizeAnalyzeResponses);
    }

    @ApiOperation("空间用户情况分析")
    @PostMapping("/user")
    public BaseResponse<List<SpaceUserAnalyzeResponse>> getSpaceUserAnalyze(
            @RequestBody SpaceUserAnalyzeRequest spaceUserAnalyzeRequest
            , HttpServletRequest request
    ) {
        User loginUser = userService.getLoginUser(request);
        if (spaceUserAnalyzeRequest == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        List<SpaceUserAnalyzeResponse> spaceUserAnalyzeResponses = spaceAnalyzeService.spaceUserAnalyze(spaceUserAnalyzeRequest, loginUser);
        return ResultUtils.success(spaceUserAnalyzeResponses);
    }

    @ApiOperation("空间使用排名")
    @PostMapping("/rank")
    public BaseResponse<List<Space>> getSpaceRankAnalyze(@RequestBody SpaceRankAnalyzeRequest spaceRankAnalyzeRequest, HttpServletRequest request) {
        User loginUser = userService.getLoginUser(request);
        List<Space> spaceList = spaceAnalyzeService.getSpaceRankAnalyze(spaceRankAnalyzeRequest, loginUser);
        return ResultUtils.success(spaceList);
    }
}
