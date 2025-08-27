package com.picture.picturebacked.manager;

import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.RandomUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.http.HttpResponse;
import cn.hutool.http.HttpStatus;
import cn.hutool.http.HttpUtil;
import cn.hutool.http.Method;
import com.picture.picturebacked.config.CosClientConfig;
import com.picture.picturebacked.exception.BusinessException;
import com.picture.picturebacked.exception.ErrorCode;
import com.picture.picturebacked.exception.ThrowUtils;
import com.picture.picturebacked.model.dto.file.UploadPictureResult;
import com.picture.picturebacked.model.enums.PictureSuffixEnum;
import com.qcloud.cos.model.PutObjectResult;
import com.qcloud.cos.model.ciModel.persistence.ImageInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import javax.annotation.Resource;
import java.io.File;
import java.io.IOException;
import java.net.MalformedURLException;
import java.net.URL;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;


@Slf4j
@Service
@Deprecated
public class FileManager {
    @Resource
    private CosClientConfig cosClientConfig;
    @Resource
    private CosManager cosManager;
    // 上传图片
    public UploadPictureResult uploadPicture(MultipartFile multipartFile, String uploadPathPrefix) {
        // 校验图片
        validPicture(multipartFile);
        // 图片上传地址
        // 获取当前日期
        LocalDate currentDate = LocalDate.now();
        // 定义格式化器
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
        // 格式化日期为时间戳
        String dateTimestamp = currentDate.format(formatter);
        String randomPrefix = RandomUtil.randomString(16);
        String originalFilename = multipartFile.getOriginalFilename();
        String picName = null;
        if (originalFilename != null) {
            picName = originalFilename.substring(0, originalFilename.lastIndexOf("."));
        }
        // 拼接图片上传路径
        String filepath = String.format("%s/%s-%s-%s", uploadPathPrefix, dateTimestamp, randomPrefix, originalFilename);
        // 上传文件
        File file = null;
        try {
            file = File.createTempFile(filepath, null);
            // 上传文件
            multipartFile.transferTo(file);
            PutObjectResult putObjectResult = cosManager.putPictureObject(filepath, file);
            // 拿到图片信息
            ImageInfo imageInfo = putObjectResult.getCiUploadResult().getOriginalInfo().getImageInfo();
            // 封装图片信息
            UploadPictureResult uploadPictureResult = new UploadPictureResult();
            // 计算宽高
            int width = imageInfo.getWidth();
            int height = imageInfo.getHeight();
            double picScale = NumberUtil.round(width * 1.0 / height, 2).doubleValue();

            uploadPictureResult.setUrl(cosClientConfig.getHost() + "/" + filepath);
            uploadPictureResult.setPicName(picName);
            uploadPictureResult.setPicSize(multipartFile.getSize());
            uploadPictureResult.setPicWidth(width);
            uploadPictureResult.setPicHeight(height);
            uploadPictureResult.setPicScale(picScale);
            uploadPictureResult.setPicFormat(imageInfo.getFormat());

            // 返回可访问地址
            return uploadPictureResult;
        } catch (Exception e) {
            log.error("file upload error, filepath = " + filepath, e);
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "上传失败");
        } finally {
            deleteTempFile(file);
        }
    }

    /**
     * 校验图片
     */
    private void validPicture(MultipartFile multipartFile) {
        ThrowUtils.throwIf(multipartFile == null, ErrorCode.PARAMS_ERROR, "文件参数为空");
        // 校验文件大小
        long fileSize = multipartFile.getSize();
        // 表示一兆
        long ONE_MB = 1024 * 1024;
        ThrowUtils.throwIf(fileSize >5 * ONE_MB, ErrorCode.PARAMS_ERROR, "文件大小不能超过5MB");
        // 校验文件格式后缀
        String originalFilename = multipartFile.getOriginalFilename();
        if (originalFilename == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "文件为空");
        }
        String suffix = originalFilename.substring(originalFilename.lastIndexOf("."));
        PictureSuffixEnum suffixEnum = PictureSuffixEnum.getEnumByValue(suffix);
        if (suffixEnum == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "文件格式错误");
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
     * 上传图片（通过URL）
     */
    public UploadPictureResult uploadPictureByUrl(String fileUrl, String uploadPathPrefix) {
        // 检验图片
        validPictureByUrl(fileUrl);
        // 获取当前日期
        LocalDate currentDate = LocalDate.now();
        // 定义格式化器
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
        // 格式化日期为时间戳
        String dateTimestamp = currentDate.format(formatter);
        String randomPrefix = RandomUtil.randomString(16);
        String originalFilename = FileUtil.mainName(fileUrl);
        String picName = null;
        if (originalFilename != null) {
            picName = originalFilename.substring(0, originalFilename.lastIndexOf("."));
        }
        // 拼接图片上传路径
        String filepath = String.format("%s/%s-%s-%s", uploadPathPrefix, dateTimestamp, randomPrefix, originalFilename);
        // 上传文件
        File file = null;
        try {
            file = File.createTempFile(filepath, null);
            // 下载图片
            HttpUtil.downloadFile(fileUrl, file);
            // 上传文件
            PutObjectResult putObjectResult = cosManager.putPictureObject(filepath, file);
            // 拿到图片信息
            ImageInfo imageInfo = putObjectResult.getCiUploadResult().getOriginalInfo().getImageInfo();
            // 封装图片信息
            UploadPictureResult uploadPictureResult = new UploadPictureResult();
            // 计算宽高
            int width = imageInfo.getWidth();
            int height = imageInfo.getHeight();
            double picScale = NumberUtil.round(width * 1.0 / height, 2).doubleValue();

            uploadPictureResult.setUrl(cosClientConfig.getHost() + "/" + filepath);
            uploadPictureResult.setPicName(picName);
            uploadPictureResult.setPicSize(file.length());
            uploadPictureResult.setPicWidth(width);
            uploadPictureResult.setPicHeight(height);
            uploadPictureResult.setPicScale(picScale);
            uploadPictureResult.setPicFormat(imageInfo.getFormat());

            // 返回可访问地址
            return uploadPictureResult;
        } catch (IOException e) {
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "上传失败");
        } finally {
            // 删除临时文件
            deleteTempFile(file);
        }
    }

    private void validPictureByUrl(String fileUrl) {
        ThrowUtils.throwIf(StrUtil.isBlank(fileUrl), ErrorCode.PARAMS_ERROR);
        // 检验是否是URL
        try {
            new URL(fileUrl);
        } catch (MalformedURLException e) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "仅支持http和https协议");
        }

        // 校验协议
        if (!fileUrl.startsWith("http://") && !fileUrl.startsWith("https://")) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "url协议错误");
        }
        HttpResponse response = null;
        try {
            // 发送header请求，校验文件是否存在
            response = HttpUtil.createRequest(Method.HEAD, fileUrl).execute();
            if (response.getStatus() != HttpStatus.HTTP_OK) {
                // 未正常返回，直接退出
                return;
            }
            // 校验文件类型
            String contentType = response.header("Content-Type");
            if (StrUtil.isNotBlank(contentType)) {
                // 允许的文件类型
                List<String> suffixList = PictureSuffixEnum.suffixList();
                suffixList.replaceAll(string -> "image/" + StrUtil.subAfter(string, ".", true));
                // 若允许的文件类型不包含contentType，则抛出异常
                if (!suffixList.contains(contentType.toLowerCase())) {
                    throw new BusinessException(ErrorCode.PARAMS_ERROR, "文件格式错误");
                }
            }
            // 校验文件大小
            String contentLengthStr = response.header("Content-Length");
            try {
                long contentLength = NumberUtil.parseLong(contentLengthStr);
                long ONE_MB = 1024 * 1024;
                if (contentLength > 5 * ONE_MB) {
                    throw new BusinessException(ErrorCode.PARAMS_ERROR, "文件大小不能超过5MB");
                }
            } catch (NumberFormatException e) {
                throw new BusinessException(ErrorCode.PARAMS_ERROR, "文件大小格式错误");
            }
        }
        finally {
            if (response != null) {
                response.close();
            }
        }
    }

}
