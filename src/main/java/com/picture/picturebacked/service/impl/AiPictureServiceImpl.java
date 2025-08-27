package com.picture.picturebacked.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.http.HttpUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.picture.picturebacked.config.CosClientConfig;
import com.picture.picturebacked.exception.BusinessException;
import com.picture.picturebacked.exception.ErrorCode;
import com.picture.picturebacked.exception.ThrowUtils;
import com.picture.picturebacked.manager.CosManager;
import com.picture.picturebacked.manager.generation.PictureGeneration;
import com.picture.picturebacked.mapper.PictureMapper;
import com.picture.picturebacked.model.dto.file.UploadPictureResult;
import com.picture.picturebacked.model.dto.pictrue.PictureGenerationRequest;
import com.picture.picturebacked.model.entity.Picture;
import com.picture.picturebacked.model.entity.Space;
import com.picture.picturebacked.model.entity.User;
import com.picture.picturebacked.model.enums.SpaceTypeEnum;
import com.picture.picturebacked.model.vo.picture.PictureVO;
import com.picture.picturebacked.service.AiPictureService;
import com.picture.picturebacked.service.SpaceService;
import com.picture.picturebacked.service.UserService;
import com.qcloud.cos.model.PutObjectResult;
import com.qcloud.cos.model.ciModel.persistence.ImageInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import javax.annotation.Resource;
import java.io.File;
import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Date;
import java.util.UUID;

@Slf4j
@Service
public class AiPictureServiceImpl extends ServiceImpl<PictureMapper, Picture>
        implements AiPictureService {

    @Resource
    private PictureGeneration  pictureGeneration;
    @Resource
    private CosManager cosManager;
    @Resource
    private UserService userService;
    @Resource
    private CosClientConfig cosClientConfig;
    @Resource
    private SpaceService spaceService;
    /**
     * Ai 生成图片
     */
    @Override
    public PictureVO generationPicture(PictureGenerationRequest pictureGenerationRequest, User loginUser) {
        // 获取用户输入
        String input = pictureGenerationRequest.getInput();
        if (StrUtil.isBlank(input)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "输入内容为空");
        }
        String prompt = input + "动漫风格";
        // 获取ai生成图片url
        String generationUrl = pictureGeneration.generationPicture(prompt);
        // 构建图片url前缀
        String uploadPathPrefix = String.format("AiPicture/%s", loginUser.getId());
        File file = null;
        Picture picture = new Picture();
        try {
            file  = File.createTempFile(uploadPathPrefix, null);
            HttpUtil.downloadFile(generationUrl, file);
            String fileName = StrUtil.subBefore(file.getName(), ".", true);
            // 上传图片
            String filepath = String.format("%s/%s.jpg", uploadPathPrefix, fileName);
            PutObjectResult putObjectResult = cosManager.putPictureObject(filepath, file);
            ImageInfo imageInfo = putObjectResult.getCiUploadResult().getOriginalInfo().getImageInfo();
            UploadPictureResult  uploadPictureResult = new UploadPictureResult();
            uploadPictureResult.setUrl(cosClientConfig.getHost() + "/" + filepath);
            // 设置ai生成的图片名称
            // 获取当前日期
            LocalDate currentDate = LocalDate.now();
            // 定义格式化器
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
            // 格式化日期为时间戳
            String dateTimestamp = currentDate.format(formatter);
            String uuId = UUID.randomUUID().toString();
            String picName = String .format("AI生成图片-%s-%s",  dateTimestamp,  uuId);
            uploadPictureResult.setPicName(picName);
            uploadPictureResult.setPicSize(FileUtil.size(file));
            uploadPictureResult.setPicWidth(imageInfo.getWidth());
            uploadPictureResult.setPicHeight(imageInfo.getHeight());
            double picScale = (double) imageInfo.getWidth() / imageInfo.getHeight();
            uploadPictureResult.setPicScale(picScale);
            uploadPictureResult.setPicFormat(imageInfo.getFormat());
            // 构建图片信息
            BeanUtil.copyProperties(uploadPictureResult, picture);
            picture.setName(uploadPictureResult.getPicName());
            picture.setCategory("AI生成");
            picture.setUserId(loginUser.getId());
            this.addSpacePicture(picture);
            picture.setCreateTime(new Date());
            // 操作数据库
            boolean result = this.saveOrUpdate(picture);
            ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR, "图片保存失败");
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        finally {
            deleteTempFile(file);
        }
        PictureVO pictureVO = PictureVO.objToVo(picture);
        pictureVO.setUser(userService.getUserVO(loginUser));
        // 返回响应
        return pictureVO;
    }

    @Override
    public PictureVO queryPicture(PictureGenerationRequest pictureGenerationRequest, User loginUser) {
        return null;
    }

    /**
     * 删除临时文件
     */
    public void deleteTempFile(File file) {
        if (file == null) {
            return;
        }
        // 删除临时文件
        boolean delete = file.delete();
        if (!delete) {
            log.error("file delete error, filepath = {}", file.getAbsoluteFile());
        }
    }

    private void addSpacePicture(Picture picture) {
        // 查询用户空间
        Space space = spaceService.getOne(new QueryWrapper<Space>().eq("userId", picture.getUserId())
                .eq("spaceType", SpaceTypeEnum.PRIVATE.getValue()));
        if (space == null) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "用户空间不存在");
        }
        picture.setSpaceId(space.getId());
    }
}
