package com.picture.picturebacked.manager;

import cn.hutool.core.io.FileUtil;
import com.picture.picturebacked.config.CosClientConfig;

import com.picture.picturebacked.model.dto.pictrue.DeletePictureRequest;
import com.qcloud.cos.COSClient;
import com.qcloud.cos.model.*;
import com.qcloud.cos.model.ciModel.persistence.PicOperations;
import org.springframework.stereotype.Component;
import javax.annotation.Resource;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

@Component
public class CosManager {

    @Resource
    private CosClientConfig cosClientConfig;
    @Resource
    private COSClient cosClient;


    /**
     * 上传对象
     * @param key
     * @param file
     * @return
     */
    public PutObjectResult putObject(String key, File file) {
        PutObjectRequest putObjectRequest = new PutObjectRequest(cosClientConfig.getBucket(), key, file);
        return cosClient.putObject(putObjectRequest);
    }

    /**
     * 下载对象
     * @param key
     * @return
     */
    public COSObject getObject(String key) {
        GetObjectRequest getObjectRequest = new GetObjectRequest(cosClientConfig.getBucket(), key);
        return cosClient.getObject(getObjectRequest);
    }

    /**
     * 删除对象
     */
    public void deleteObject(String key) {
        DeleteObjectRequest deleteObjectRequest  = new DeleteObjectRequest(cosClientConfig.getBucket(), key);
        cosClient.deleteObject(deleteObjectRequest);
    }

    /**
     * 上传对象(附带图片信息)
     * @param key
     * @param file
     * @return
     */
    public PutObjectResult putPictureObject(String key, File file) {
        PutObjectRequest putObjectRequest = new PutObjectRequest(cosClientConfig.getBucket(), key, file);
        // 对图片进行处理（获取基本信息也被视作为一种处理）
        PicOperations picOperations = new PicOperations();
        // 1 表示返回原图信息
        picOperations.setIsPicInfo(1);
        List<PicOperations.Rule> rules = new ArrayList<>();
//        // 图片压缩（转成 webp 格式）
//        String webpKey = FileUtil.mainName(key) + ".webp";
//        PicOperations.Rule compressRule = new PicOperations.Rule();
//        compressRule.setRule("imageMogr2/format/webp");
//        compressRule.setBucket(cosClientConfig.getBucket());
//        compressRule.setFileId(webpKey);
//        rules.add(compressRule);
        // 缩略图处理
        String thumbnailKey = String.format("%s_thumbnail.%s", FileUtil.mainName(key) , FileUtil.getSuffix(key));
        PicOperations.Rule thumbnailRule = new PicOperations.Rule();
        // 缩放规则
        thumbnailRule.setRule(String.format("imageMogr2/thumbnail/%sx%s", 128, 128));
        thumbnailRule.setBucket(cosClientConfig.getBucket());
        thumbnailRule.setFileId(thumbnailKey);
        rules.add(thumbnailRule);
        // 构造处理参数
        picOperations.setRules(rules);
        putObjectRequest.setPicOperations(picOperations);
        return cosClient.putObject(putObjectRequest);
    }
}
