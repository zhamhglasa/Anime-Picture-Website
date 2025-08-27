package com.picture.picturebacked.manager.upload;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.RandomUtil;
import cn.hutool.core.util.StrUtil;
import com.picture.picturebacked.config.CosClientConfig;
import com.picture.picturebacked.exception.BusinessException;
import com.picture.picturebacked.exception.ErrorCode;
import com.picture.picturebacked.manager.CosManager;
import com.picture.picturebacked.model.dto.file.UploadPictureResult;
import com.qcloud.cos.model.PutObjectResult;
import com.qcloud.cos.model.ciModel.persistence.CIObject;
import com.qcloud.cos.model.ciModel.persistence.ImageInfo;
import com.qcloud.cos.model.ciModel.persistence.ProcessResults;
import lombok.extern.slf4j.Slf4j;
import javax.annotation.Resource;
import java.io.File;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Slf4j
public abstract class PictureUploadTemplete {

    @Resource
    private CosClientConfig cosClientConfig;
    @Resource
    private CosManager cosManager;

    /**
     * 校验图片
     */
    public abstract void validPicture(Object inputSource);

    /**
     * 获取文件原始名
     */
    public abstract String getOriginalFilename(Object inputSource);

    /**
     * 转换为临时文件
     */
    public abstract void transferToFile(Object inputSource ,File file) throws Exception;


    /**
     * 上传图片
     */
    public UploadPictureResult uploadPicture(Object inputSource ,String uploadPathPrefix) {
        // 校验图片
        validPicture(inputSource);
        // 图片上传地址
        // 获取当前日期
        LocalDate currentDate = LocalDate.now();
        // 定义格式化器
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
        // 格式化日期为时间戳
        String dateTimestamp = currentDate.format(formatter);
        String uuId = RandomUtil.randomString(16);
        // 获取原始图片名
        String originalFilename = getOriginalFilename(inputSource);
        String picName = null;
        if (originalFilename != null) {
            //picName = originalFilename.substring(0, originalFilename.lastIndexOf("."));
            picName = StrUtil.subBefore(originalFilename, ".", true);
        }
        // 原始文件后缀
        String suffix = FileUtil.getSuffix(originalFilename);
        String mainName = String.format("%s-%s-%s.%s", dateTimestamp, uuId, picName, suffix);
        // 拼接图片上传路径
        String filepath = String.format("%s/%s", uploadPathPrefix, mainName);
        // 上传文件
        File file = null;
        try {
            file = File.createTempFile(FileUtil.mainName(filepath), null);
            // 转换为临时文件
            transferToFile(inputSource, file);
            // 上传文件
            PutObjectResult putObjectResult = cosManager.putPictureObject(filepath, file);
            ImageInfo imageInfo = putObjectResult.getCiUploadResult().getOriginalInfo().getImageInfo();
            // 获取处理结果
            ProcessResults processResults = putObjectResult.getCiUploadResult().getProcessResults();
            if (processResults == null) {
                throw new BusinessException(ErrorCode.OPERATION_ERROR, "处理图片失败");
            }
            List<CIObject> ciObjectList = processResults.getObjectList();
            CIObject thumbnailCiObject = null;
            if (CollUtil.isNotEmpty(ciObjectList)) {
                // 获取缩略图
                thumbnailCiObject = ciObjectList.get(0);
            }
            // 封装原图结果
            if (thumbnailCiObject == null) {
                throw new BusinessException(ErrorCode.OPERATION_ERROR, "处理图片失败");
            }
            return buildResult(filepath, file, picName, imageInfo, thumbnailCiObject);
        } catch (Exception e) {
            log.error("file upload error, filepath = " + filepath, e.fillInStackTrace());
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "上传失败");
        } finally {
            deleteTempFile(file);
        }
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

    /**
     * 封装返回结果图片信息
     */
    private UploadPictureResult buildResult(String filepath, File file, String picName, ImageInfo imageInfo, CIObject thumbnailCiObject) {
        // 封装图片信息
        UploadPictureResult uploadPictureResult = new UploadPictureResult();
        // 计算宽高
        int width = imageInfo.getWidth();
        int height = imageInfo.getHeight();
        double picScale = NumberUtil.round(width * 1.0 / height, 2).doubleValue();
        // 设置缩略图url
        uploadPictureResult.setThumbnailUrl(cosClientConfig.getHost() + "/" + thumbnailCiObject.getKey());
        uploadPictureResult.setUrl(cosClientConfig.getHost() + "/" + filepath);
        uploadPictureResult.setPicName(picName);
        uploadPictureResult.setPicSize(FileUtil.size(file));
        uploadPictureResult.setPicWidth(width);
        uploadPictureResult.setPicHeight(height);
        uploadPictureResult.setPicScale(picScale);
        uploadPictureResult.setPicFormat(imageInfo.getFormat());
        // 返回可访问地址
        return uploadPictureResult;
    }

//    /**
//     * 封装返回结果处理后的图片信息
//     * @param imageInfo
//     * @param picName
//     * @return
//     */
//    private UploadPictureResult buildResult(File file, ImageInfo imageInfo,CIObject thumbnailCiObject, String picName) {
//        // 封装图片信息
//        UploadPictureResult uploadPictureResult = new UploadPictureResult();
//        // 计算宽高
//        int width = imageInfo.getWidth();
//        int height = imageInfo.getHeight();
//        double picScale = NumberUtil.round(width * 1.0 / height, 2).doubleValue();
//
//        uploadPictureResult.setPicName(picName);
//        uploadPictureResult.setPicSize(FileUtil.size(file));
//        uploadPictureResult.setPicWidth(width);
//        uploadPictureResult.setPicHeight(height);
//        uploadPictureResult.setPicScale(picScale);
//        uploadPictureResult.setPicFormat(imageInfo.getFormat());
//        // 返回结果
//        return uploadPictureResult;
//    }

}
