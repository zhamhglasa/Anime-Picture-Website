package com.picture.picturebacked.manager.upload;

import com.picture.picturebacked.config.CosClientConfig;
import com.picture.picturebacked.exception.BusinessException;
import com.picture.picturebacked.exception.ErrorCode;
import com.picture.picturebacked.exception.ThrowUtils;
import com.picture.picturebacked.manager.CosManager;
import com.picture.picturebacked.model.enums.PictureSuffixEnum;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import java.io.File;
import java.io.IOException;

@Service
public class FilepictureUpload extends PictureUploadTemplete{

    @Resource
    private CosClientConfig cosClientConfig;
    @Resource
    private CosManager cosManager;
    /**
     * 检验图片
     * @param inputSource 输入源
     */
    @Override
    public void validPicture(Object inputSource) {
        MultipartFile multipartFile = (MultipartFile) inputSource;
        ThrowUtils.throwIf(inputSource == null, ErrorCode.PARAMS_ERROR, "文件参数为空");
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
     * 获取原始文件名
     * @param inputSource
     * @return
     */
    @Override
    public String getOriginalFilename(Object inputSource) {
        MultipartFile multipartFile = (MultipartFile) inputSource;
        String originalFilename = null;
        if (multipartFile != null) {
             originalFilename = multipartFile.getOriginalFilename();
        }
        return originalFilename;
    }

    /**
     * 转换为文件
     *
     * @param inputSource
     * @param file
     * @return
     */
    @Override
    public void transferToFile(Object inputSource, File file) throws IOException {
        MultipartFile multipartFile = (MultipartFile) inputSource;
        // 转换为临时文件
        multipartFile.transferTo(file);
    }
}
