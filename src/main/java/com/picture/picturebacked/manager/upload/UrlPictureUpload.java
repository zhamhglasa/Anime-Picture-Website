package com.picture.picturebacked.manager.upload;

import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.http.HttpResponse;
import cn.hutool.http.HttpStatus;
import cn.hutool.http.HttpUtil;
import cn.hutool.http.Method;
import com.picture.picturebacked.config.CosClientConfig;
import com.picture.picturebacked.exception.BusinessException;
import com.picture.picturebacked.exception.ErrorCode;
import com.picture.picturebacked.exception.ThrowUtils;
import com.picture.picturebacked.manager.CosManager;
import com.picture.picturebacked.model.dto.file.UploadPictureResult;
import com.picture.picturebacked.model.enums.PictureSuffixEnum;
import com.qcloud.cos.model.PutObjectResult;
import com.qcloud.cos.model.ciModel.persistence.ImageInfo;
import org.springframework.stereotype.Service;
import javax.annotation.Resource;
import java.io.File;
import java.net.MalformedURLException;
import java.net.URL;
import java.util.List;

@Service
public class UrlPictureUpload extends PictureUploadTemplete{

    @Resource
    private CosClientConfig cosClientConfig;
    @Resource
    private CosManager cosManager;
    @Override
    public void validPicture(Object inputSource) {
        String fileUrl = (String) inputSource;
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
        try (HttpResponse response = HttpUtil.createRequest(Method.HEAD, fileUrl).execute()) {
            // 发送header请求，校验文件是否存在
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
    }

    @Override
    public String getOriginalFilename(Object inputSource) {
        String fileUrl = (String) inputSource;
        // 获取带上文件格式后缀的文件名
        String originalFilename =FileUtil.mainName(fileUrl);
        String suffix = StrUtil.subAfter(fileUrl, ".", true);
        return originalFilename + "." + suffix;
    }

    @Override
    public void transferToFile(Object inputSource, File file) {
        String fileUrl = (String) inputSource;
        // 下载图片
        HttpUtil.downloadFile(fileUrl, file);
    }
}
