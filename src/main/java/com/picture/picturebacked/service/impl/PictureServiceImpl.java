package com.picture.picturebacked.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.ObjUtil;
import cn.hutool.core.util.RandomUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.benmanes.caffeine.cache.Cache;
import com.picture.picturebacked.api.AliYunAiApi;
import com.picture.picturebacked.api.model.CreateOutPaintingTaskRequest;
import com.picture.picturebacked.api.response.CreateOutPaintingTaskResponse;
import com.picture.picturebacked.common.ResultUtils;
import com.picture.picturebacked.config.CaffeineConfig;
import com.picture.picturebacked.config.CosClientConfig;
import com.picture.picturebacked.exception.BusinessException;
import com.picture.picturebacked.exception.ErrorCode;
import com.picture.picturebacked.exception.ThrowUtils;
import com.picture.picturebacked.manager.CosManager;
import com.picture.picturebacked.manager.upload.FilepictureUpload;
import com.picture.picturebacked.manager.upload.PictureUploadTemplete;
import com.picture.picturebacked.manager.upload.UrlPictureUpload;
import com.picture.picturebacked.mapper.PictureMapper;
import com.picture.picturebacked.model.dto.file.UploadPictureResult;
import com.picture.picturebacked.model.dto.pictrue.*;
import com.picture.picturebacked.model.entity.Picture;
import com.picture.picturebacked.model.entity.Space;
import com.picture.picturebacked.model.entity.User;
import com.picture.picturebacked.model.enums.PictureReviewStatusEnum;
import com.picture.picturebacked.model.enums.UserRoleEnum;
import com.picture.picturebacked.model.vo.picture.PictureVO;
import com.picture.picturebacked.model.vo.user.UserVO;
import com.picture.picturebacked.service.PictureService;
import com.picture.picturebacked.service.SpaceService;
import com.picture.picturebacked.service.UserService;
import lombok.extern.slf4j.Slf4j;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.util.DigestUtils;
import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
* @author zhang
* @description 针对表【picture(图片)】的数据库操作Service实现
* @createDate 2025-04-29 23:17:04
*/
@Slf4j
@Service
public class PictureServiceImpl extends ServiceImpl<PictureMapper, Picture>
    implements PictureService {

    @Resource
    private UserService userService;
    @Resource
    private FilepictureUpload filepictureUpload;
    @Resource
    private UrlPictureUpload urlPictureUpload;
    @Resource
    private CaffeineConfig caffeineConfig;
    @Resource
    private StringRedisTemplate stringRedisTemplate;
    @Resource
    private SpaceService spaceService;
    @Resource
    private TransactionTemplate transactionTemplate;
    @Resource
    private CosManager cosManager;
    @Resource
    private CosClientConfig cosClientConfig;
    @Autowired
    private PictureMapper pictureMapper;
    @Resource
    private AliYunAiApi aliYunAiApi;

    /**
     * 上传图片
     */
    @Override
    public PictureVO uploadPicture(UploadPictureRequest uploadPictureRequest, Object inputSource, User loginUser) {
        // 校验参数
        ThrowUtils.throwIf(uploadPictureRequest == null, ErrorCode.PARAMS_ERROR);
        // 查询数据库是否有该记录，没有新增，有则更新
        Long pictureId = uploadPictureRequest.getId();
        // 更新图片
        if (pictureId != null) {
            Picture oldPicture = getById(pictureId);
            if (oldPicture == null){
                throw new BusinessException(ErrorCode.NOT_FOUND_ERROR);
            }
            // 权限校验,仅本人和管理员可编辑
            if (loginUser.getId().equals(oldPicture.getUserId()) || loginUser.getUserRole().equals(UserRoleEnum.ADMIN.getValue())){
                throw new BusinessException(ErrorCode.NO_AUTH_ERROR);
            }
        }
        String uploadPathPrefix;
        // 判断是否有spaceId,上传私有空间
        Long spaceId = uploadPictureRequest.getSpaceId();
        if (spaceId != null) {
            Space space = spaceService.getById(spaceId);
            if (space == null) {
                throw new BusinessException(ErrorCode.NOT_FOUND_ERROR, "空间不存在");
            }
            // 校验空间权限,只有空间管理员可访问
            if (!space.getUserId().equals(loginUser.getId())) {
                throw new BusinessException(ErrorCode.NO_AUTH_ERROR, "没有权限访问该空间");
            }
            // 校验空间额度
            if (space.getTotalCount() > space.getMaxCount()) {
                throw new BusinessException(ErrorCode.OPERATION_ERROR, "空间条数不足");
            }
            if (space.getTotalSize() > space.getMaxSize()) {
                throw new BusinessException(ErrorCode.OPERATION_ERROR, "空间大小不足");
            }
            // 上传图片按照空间id划分目录
            uploadPathPrefix = String.format("private/%s", space.getId());
        } else {
            // 上传图片，按照用户id划分目录
            uploadPathPrefix = String.format("public/%s", loginUser.getId());
        }
        PictureUploadTemplete pictureUploadTemplete = filepictureUpload;
        if (inputSource instanceof String) {
            // 输入源的是url，调用url上传图片
            pictureUploadTemplete = urlPictureUpload;
        }
        UploadPictureResult uploadPictureResult = pictureUploadTemplete.uploadPicture(inputSource, uploadPathPrefix);
        if (uploadPictureResult == null) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "上传图片失败");
        }
        // 更新数据库中的图片信息
        Picture picture = new Picture();
        BeanUtil.copyProperties(uploadPictureResult, picture);
        String picName = uploadPictureRequest.getPicName();
        if (StrUtil.isBlank(picName)) {
            picName = uploadPictureResult.getPicName();
        }
        picture.setName(picName);
        picture.setEditTime(new Date());
        picture.setUserId(loginUser.getId());
        picture.setSpaceId(uploadPictureRequest.getSpaceId());
        this.fillReviewParam(picture, loginUser);
        // 事务管理操作数据库和更新空间额度
        transactionTemplate.execute(status -> {
            boolean result = this.saveOrUpdate(picture);
            if (!result) {
                throw new BusinessException(ErrorCode.OPERATION_ERROR, "更新图片信息失败");
            }
            if (spaceId != null) {
                // 更新空间额度
                boolean update = spaceService.lambdaUpdate()
                        .eq(Space::getId, spaceId)
                        .setSql("totalCount = totalCount + 1")
                        .setSql("totalSize = totalSize + " + picture.getPicSize())
                        .update();
                if (!update) {
                    throw new BusinessException(ErrorCode.OPERATION_ERROR, "更新空间额度失败");
                }
            }
            return picture;
        });
        return PictureVO.objToVo(picture);
    }

    /**
     * 将查询请求封装成queryWrapper对象
     */
    @Override
    public QueryWrapper<Picture> getQueryWrapper(PictureQueryRequest pictureQueryRequest) {
        QueryWrapper<Picture> queryWrapper = new QueryWrapper<>();
        if (pictureQueryRequest == null) {
            return queryWrapper;
        }
        Long id = pictureQueryRequest.getId();
        String name = pictureQueryRequest.getName();
        String introduction = pictureQueryRequest.getIntroduction();
        String category = pictureQueryRequest.getCategory();
        List<String> tags = pictureQueryRequest.getTags();
        Long picSize = pictureQueryRequest.getPicSize();
        Integer picWidth = pictureQueryRequest.getPicWidth();
        Integer picHeight = pictureQueryRequest.getPicHeight();
        Double picScale = pictureQueryRequest.getPicScale();
        String picFormat = pictureQueryRequest.getPicFormat();
        String searchText = pictureQueryRequest.getSearchText();
        String sortField = pictureQueryRequest.getSortField();
        String sortOrder = pictureQueryRequest.getSortOrder();
        Integer reviewStatus = pictureQueryRequest.getReviewStatus();
        String reviewMessage = pictureQueryRequest.getReviewMessage();
        Long reviewerId = pictureQueryRequest.getReviewerId();
        Long spaceId = pictureQueryRequest.getSpaceId();
        boolean nullSpaceId = pictureQueryRequest.isNullSpaceId();
        Date startEditTime = pictureQueryRequest.getStartEditTime();
         Date endEditTime = pictureQueryRequest.getEndEditTime();
        if (StrUtil.isNotBlank(searchText)) {
            queryWrapper.and(qw -> qw.like("name", searchText)
                    .or()
                    .like("introduction", searchText));
        }
        queryWrapper.eq(id != null, "id", id);
        queryWrapper.like(StrUtil.isNotBlank(name), "name", name);
        queryWrapper.like(StrUtil.isNotBlank(introduction), "introduction", introduction);
        queryWrapper.like(StrUtil.isNotBlank(category), "category", category);
        queryWrapper.eq(picSize != null, "picSize", picSize);
        queryWrapper.eq(picWidth != null, "picWidth", picWidth);
        queryWrapper.eq(picHeight != null, "picHeight", picHeight);
        queryWrapper.eq(picScale != null, "picScale", picScale);
        queryWrapper.like(StrUtil.isNotBlank(picFormat), "picFormat", picFormat);
        queryWrapper.eq(ObjUtil.isNotEmpty(reviewStatus), "reviewStatus", reviewStatus);
        queryWrapper.like(StrUtil.isNotBlank(reviewMessage), "reviewMessage", reviewMessage);
        queryWrapper.eq(ObjUtil.isNotEmpty(reviewerId), "reviewerId", reviewerId);
        queryWrapper.eq(ObjUtil.isNotEmpty(spaceId), "spaceId", spaceId);
        queryWrapper.isNull(nullSpaceId,"spaceId");
        queryWrapper.ge( startEditTime != null, "editTime", startEditTime);
        queryWrapper.le( endEditTime != null, "editTime", endEditTime);
        // 标签查询条件
        if (tags != null &&!tags.isEmpty()) {
            for (String tag : tags) {
                queryWrapper.like("tags","\"" + tag + "\"");
            }
        }
        // 排序
        queryWrapper.orderBy(StrUtil.isNotBlank(sortField), sortOrder.equals("ascend"), sortField);
        return queryWrapper;
    }

    /**
     * 封装单个图片信息
     */
    @Override
    public PictureVO getPictureVO(Picture picture, HttpServletRequest request) {
        // 对象转封装类
        PictureVO pictureVO = PictureVO.objToVo(picture);
        // 关联查询用户信息
        Long userId = picture.getUserId();
        if (userId != null && userId > 0) {
            User user = userService.getById(userId);
            UserVO userVO = userService.getUserVO(user);
            pictureVO.setUser(userVO);
        }
        return pictureVO;
    }

    /**
     * 分页获取图片封装
     */
    @Override
    public Page<PictureVO> getPictureVOPage(Page<Picture> picturePage, HttpServletRequest request) {
        List<Picture> pictureList = picturePage.getRecords();
        Page<PictureVO> pictureVOPage = new Page<>(picturePage.getCurrent(), picturePage.getSize(), picturePage.getTotal());
        if (CollUtil.isEmpty(pictureList)) {
            return pictureVOPage;
        }
        // 对象列表 => 封装对象列表
        List<PictureVO> pictureVOList = pictureList.stream().map(PictureVO::objToVo).collect(Collectors.toList());
        // 1. 关联查询用户信息
        Set<Long> userIdSet = pictureList.stream().map(Picture::getUserId).collect(Collectors.toSet());
        Map<Long, List<User>> userIdUserListMap = userService.listByIds(userIdSet).stream()
                .collect(Collectors.groupingBy(User::getId));
        // 2. 填充信息
        pictureVOList.forEach(pictureVO -> {
            Long userId = pictureVO.getUserId();
            User user = null;
            if (userIdUserListMap.containsKey(userId)) {
                user = userIdUserListMap.get(userId).get(0);
            }
            pictureVO.setUser(userService.getUserVO(user));
        });
        pictureVOPage.setRecords(pictureVOList);
        return pictureVOPage;
    }

    /**
     * 校验图片信息
     */
    @Override
    public void validPicture(Picture picture) {
        ThrowUtils.throwIf(picture == null, ErrorCode.PARAMS_ERROR);
        // 从对象中取值
        Long id = picture.getId();
        String url = picture.getUrl();
        String introduction = picture.getIntroduction();
        // 修改数据时，id 不能为空，有参数则校验
        ThrowUtils.throwIf(ObjUtil.isNull(id), ErrorCode.PARAMS_ERROR, "id 不能为空");
        if (StrUtil.isNotBlank(url)) {
            ThrowUtils.throwIf(url.length() > 1024, ErrorCode.PARAMS_ERROR, "url 过长");
        }
        if (StrUtil.isNotBlank(introduction)) {
            ThrowUtils.throwIf(introduction.length() > 800, ErrorCode.PARAMS_ERROR, "简介过长");
        }
    }

    /**
     * 审核图片
     */
    @Override
    public Boolean doReviewPicture(PictureReviewRequest pictureReviewRequest, User loginUser) {
        // 校验参数
        Long id = pictureReviewRequest.getId();
        PictureReviewStatusEnum reviewStatusEnum = PictureReviewStatusEnum
                .getEnumByValue(pictureReviewRequest.getReviewStatus());
        ThrowUtils.throwIf( id == null || reviewStatusEnum == null ||
                reviewStatusEnum.equals(PictureReviewStatusEnum.REVIEWING), ErrorCode.PARAMS_ERROR);
        // 判断图片是否存在
        Picture oldPicture = getById(id);
        if (oldPicture == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR);
        }
        // 判断是否重复审核
        if (pictureReviewRequest.getReviewStatus().equals(oldPicture.getReviewStatus())) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "审核状态重复");
        }
        // 数据库操作
        Picture updatePicture = new Picture();
        BeanUtils.copyProperties(pictureReviewRequest, updatePicture);
        updatePicture.setReviewerId(loginUser.getId());
        updatePicture.setReviewTime(new Date());
        boolean result = saveOrUpdate(updatePicture);
        ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR);
        return true;
    }

    /**
     * 填充审核参数
     */
    @Override
    public void fillReviewParam(Picture picture, User loginUser) {
        if (userService.isAdmin(loginUser)) {
            // 管理员自动通过
            picture.setReviewStatus(PictureReviewStatusEnum.PASS.getValue());
            picture.setReviewerId(loginUser.getId());
            picture.setReviewMessage("管理员自动过审");
            picture.setReviewTime(new Date());
        }else {
            // 不是管理员,状态设为待审核
            picture.setReviewStatus(PictureReviewStatusEnum.REVIEWING.getValue());
        }
    }

    /**
     * 批量上传图片
     */
    @Override
    public Integer uploadPictureByBatch(PictureUploadByBatchRequest pictureUploadByBatchRequest, User loginUser) {
        // 校验参数
        String orlSearchText = pictureUploadByBatchRequest.getSearchText();
        String searchText;
        try {
            searchText = URLEncoder.encode(orlSearchText, "UTF-8");
        } catch (UnsupportedEncodingException e) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "搜索内容编码错误");
        }

        Integer count = pictureUploadByBatchRequest.getCount();
        ThrowUtils.throwIf( count > 30, ErrorCode.PARAMS_ERROR, "搜索数量不能小于0或大于20");
        // 使用jsoup抓取图片
        // 抓取地址
        String fetchUrl = "https://cn.bing.com/images/async?q=" + searchText;
        Document doc;
        try {
            doc = Jsoup.connect(fetchUrl).get();
        } catch (IOException e) {
            log.error("抓取图片失败", e);
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "抓取失败");
        }
        Element div = doc.getElementsByClass("dgcontrol").first();
        if (div == null) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "获取页面失败");
        }
        Elements imageElementList = doc.select("a.iusc");
        int uploadCount = 0;
        for (Element imageElement : imageElementList) {
            if (uploadCount >= count) {
                break;
            }
            String orgImgUrl = imageElement.attr("m");
            // 将图片地址进行处理转义成https地址
            String imgUrl = extractImageUrl(orgImgUrl);
            if (StrUtil.isBlank(imgUrl)) {
                log.info("图片地址为空");
                continue;
            }
            // 处理图片上传地址,防止出现转义问题
            int index = imgUrl.indexOf("&");
            if (index > -1) {
                imgUrl = imgUrl.substring(0, index);
            }
            // 上传图片
            UploadPictureRequest uploadPictureRequest = new UploadPictureRequest();
            String namePrefix = pictureUploadByBatchRequest.getNamePrefix();
            String picName = null;
            if (StrUtil.isNotBlank(namePrefix)) {
                picName = namePrefix + (uploadCount + 1);
            }
            uploadPictureRequest.setPicName(picName);
            // 添加异常处理
            try {
                PictureVO pictureVO = this.uploadPicture(uploadPictureRequest, imgUrl, loginUser);
                uploadCount++;
            } catch (Exception e) {
                log.error("图片上传失败", e);
            }
        }
        return uploadCount;
    }
    /**
     * 提取图片地址
     */
    public String extractImageUrl(String orgImgUrl) {
        try {
            ObjectMapper mapper = new ObjectMapper();
            JsonNode node = mapper.readTree(orgImgUrl);
            return node.get("murl").asText();
        } catch (Exception e) {
            log.error("解析图片地址失败", e);
            return null;
        }
    }
    @Override
    public Page<PictureVO> pageQueryPictureVO(PictureQueryRequest pictureQueryRequest, HttpServletRequest request) {
        // 检验参数
        long current = pictureQueryRequest.getCurrent();
        long size = pictureQueryRequest.getPageSize();
        Long spaceId = pictureQueryRequest.getSpaceId();
        String cacheKey = "";
        Cache<String, String> localCache = null;
        if (spaceId == null) {
            // 查询本地缓存，未命中则查询redis中的缓存
            String md5Key = DigestUtils.md5DigestAsHex(JSONUtil.toJsonStr(pictureQueryRequest).getBytes());
            cacheKey = "night:picture:query:page:" + md5Key;
            localCache = caffeineConfig.createLocalCaffeineCache();
            String cacheValue = localCache.getIfPresent(cacheKey);
            if (cacheValue != null) {
                Page<PictureVO> page = JSONUtil.toBean(cacheValue, Page.class);
                return page;
            }
            // 查询redis缓存
            cacheValue = stringRedisTemplate.opsForValue().get(cacheKey);
            Page<PictureVO> page = JSONUtil.toBean(cacheValue, Page.class);
            if (page.getRecords() != null && !page.getRecords().isEmpty()) {
                return page;
            }
            // 解决缓存击穿问题
            if (cacheValue != null) {
                page = JSONUtil.toBean(cacheValue, Page.class);
                return page;
            }
        }
        // 都未命中查询数据库
        // 查询数据库
        Page<Picture> pagePicture = page(new Page<>(current, size),
                this.getQueryWrapper(pictureQueryRequest));
        Page<PictureVO> page = getPictureVOPage(pagePicture, request);
        if (spaceId == null) {
            // 设置过期时间
            long randomExpireTime = 1 + RandomUtil.randomLong(1, 3);
            // 将数据写入redis缓存
            stringRedisTemplate.opsForValue().set(cacheKey, JSONUtil.toJsonStr(page), randomExpireTime, TimeUnit.MINUTES);
            // 将数据写入本地缓存
            localCache.put(cacheKey, JSONUtil.toJsonStr(page));
        }
        // 返回封装数据
        return page;
    }

    /**
     * 清理图片文件
     * @param oldPicture
     */
    @Async
    @Override
//    public void clearPictureFile(Picture oldPicture) {
//        // 判断该图片是否被多条记录使用
//        String pictureUrl = oldPicture.getUrl();
//        long count = this.lambdaQuery()
//                .eq(Picture::getUrl, pictureUrl)
//                .count();
//        // 有不止一条记录用到了该图片，不清理
//        if (count > 1) {
//            return;
//        }
//        // FIXME 注意，这里的 url 包含了域名，实际上只要传 key 值（存储路径）就够了
//        // 去除域名
//        pictureUrl = StrUtil.subAfter(pictureUrl, "https://", true);
//        cosManager.deleteObject(pictureUrl);
//        // 清理缩略图
//        String thumbnailUrl = StrUtil.subAfter(oldPicture.getThumbnailUrl(), "https://", true);
//        if (StrUtil.isNotBlank(thumbnailUrl)) {
//            cosManager.deleteObject(thumbnailUrl);
//        }
//    }
    public void clearPictureFile(Picture oldPicture) {
        // 判断该图片是否被多条记录使用
        String pictureUrl = oldPicture.getUrl();
        long count = this.lambdaQuery()
                .eq(Picture::getUrl, pictureUrl)
                .count();
        // 有不止一条记录用到了该图片，不清理
        if (count > 1) {
            return;
        }

        // 提取对象键值 (key)
        String host = cosClientConfig.getHost();
        // 确保URL以host开头
        if (pictureUrl.startsWith(host)) {
            // 去除域名，只保留对象路径部分 , +1 是为了去除开头的斜杠
            String key = pictureUrl.substring(host.length() + 1);
            // 删除原图
            cosManager.deleteObject(key);
            // 删除webp格式的压缩图像
            String webpKey = FileUtil.mainName(key) + ".webp";
            cosManager.deleteObject(webpKey);

            // 删除缩略图
            String thumbnailUrl = oldPicture.getThumbnailUrl();
            if (StrUtil.isNotBlank(thumbnailUrl)) {
                // 确保缩略图URL以host开头
                if (thumbnailUrl.startsWith(host)) {
                    String thumbnailKey = thumbnailUrl.substring(host.length() + 1);
                    cosManager.deleteObject(thumbnailKey);
                }
            }
        } else {
            log.error("无法从URL中提取对象键值: {}", pictureUrl);
        }
    }


    /**
     * 删除图片
     */
    @Override
    public Boolean deletePicture(DeletePictureRequest deletePictureRequest, User loginUser) {
        Long pictureId = deletePictureRequest.getId();
        if (pictureId == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        if (loginUser == null) {
            throw new BusinessException(ErrorCode.NOT_LOGIN_ERROR);
        }
        //判断图片是否存在
        Picture picture = this.getById(pictureId);
        if (picture == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR, "图片不存在");
        }
        // 校验图片权限
        checkPictureAuth(picture, loginUser);
        // 删除图片
        this.clearPictureFile(picture);
        Long finalSpaceId = picture.getSpaceId();
        transactionTemplate.execute(status -> {
            boolean result = this.removeById(pictureId);
            if (!result) {
                throw new BusinessException(ErrorCode.OPERATION_ERROR, "删除失败");
            }
            if (finalSpaceId != null) {
                boolean update = spaceService.lambdaUpdate().eq(Space::getId, finalSpaceId)
                        .setSql("totalCount = totalCount - 1")
                        .setSql("totalSize = totalSize - " + picture.getPicSize())
                        .update();
                if (!update) {
                    throw new BusinessException(ErrorCode.OPERATION_ERROR, "空间额度更新失败");
                }
            }
            return true;
        });
        return true;
    }
    
    /**
     * 检查图片权限
     */
    @Override
    public void checkPictureAuth(Picture picture, User loginUser) {
        Long spaceId = picture.getSpaceId();
        if (spaceId == null) {
            // 公共图库，判断是否是本人或管理员
            if (!Objects.equals(loginUser.getId(), picture.getUserId()) && !userService.isAdmin(loginUser)) {
                throw new BusinessException(ErrorCode.NO_AUTH_ERROR, "无权限");
            }
        } else {
            Space space = spaceService.getById(spaceId);
            // 私有图库，判断是否空间管理员
            if (!ObjUtil.equals(space.getUserId(), loginUser.getId())) {
                throw new BusinessException(ErrorCode.NO_AUTH_ERROR, "无权限");
            }
        }
    }

    /**
     * 编辑图片
     */
    @Override
    public Boolean editPicture(EditPictureRequest pictureEditRequest, HttpServletRequest request) {
        // 在此处将实体类和 DTO 进行转换
        Picture picture = new Picture();
        BeanUtils.copyProperties(pictureEditRequest, picture);
        // 注意将 list 转为 string
        picture.setTags(JSONUtil.toJsonStr(pictureEditRequest.getTags()));
        // 设置编辑时间
        picture.setEditTime(new Date());
        // 数据校验
        this.validPicture(picture);
        User loginUser = userService.getLoginUser(request);
        // 判断是否存在
        long id = pictureEditRequest.getId();
        Picture oldPicture = this.getById(id);
        ThrowUtils.throwIf(oldPicture == null, ErrorCode.NOT_FOUND_ERROR);
        // 检验图片权限
        this.checkPictureAuth(oldPicture, loginUser);
        // 填充审核参数
        this.fillReviewParam(picture, loginUser);
        // 操作数据库
        boolean result = this.updateById(picture);
        ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR);
        return true;
    }

    /**
     * 批量修改图片信息
     */
    @Override
    @Transactional
    public boolean editPictureByBatch(PictureEditByBatchRequest pictureEditByBatchRequest, User loginUser) {
        // 获取修改信息
        List<Long> pictureIdList = pictureEditByBatchRequest.getPictureIdList();
        Long spaceId = pictureEditByBatchRequest.getSpaceId();
        String category = pictureEditByBatchRequest.getCategory();
        List<String> tags = pictureEditByBatchRequest.getTags();
        String nameRule = pictureEditByBatchRequest.getNameRule();
        // 判断用户是否有足够的权限
        Space space = spaceService.getById(spaceId);
        if (space == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR, "空间不存在");
        }
        if (!space.getUserId().equals(loginUser.getId())) {
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR, "没有空间权限");
        }
        // 根据图片id查询图片
        List<Picture> pictureList = pictureMapper.selectByIds(pictureIdList);
        if (CollUtil.isEmpty(pictureList)) {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR, "图片不存在");
        }
        for (Picture picture : pictureList) {
            picture.setCategory(category);
            picture.setTags(JSONUtil.toJsonStr(tags));
        }
        this.fillRenameParam(pictureList, nameRule);
        boolean result = this.updateBatchById(pictureList);
        if (!result) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "修改失败");
        }
        return true;
    }

    @Override
    public CreateOutPaintingTaskResponse createPictureOutPaintingTask(CreatePictureOutPaintingTaskRequest createPictureOutPaintingTaskRequest, User loginUser) {
        // 获取图片信息
        Long pictureId = createPictureOutPaintingTaskRequest.getPictureId();
        Picture picture = Optional.ofNullable(this.getById(pictureId))
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND_ERROR));
        // 权限校验
        checkPictureAuth(picture, loginUser);
        // 构造请求参数
        CreateOutPaintingTaskRequest taskRequest = new CreateOutPaintingTaskRequest();
        CreateOutPaintingTaskRequest.Input input = new CreateOutPaintingTaskRequest.Input();
        input.setImageUrl(picture.getUrl());
        taskRequest.setInput(input);
        BeanUtil.copyProperties(createPictureOutPaintingTaskRequest, taskRequest);
        // 创建任务
        return aliYunAiApi.createOutPaintingTask(taskRequest);
    }


    /**
     * 批量修改图片名称
     */
    private void fillRenameParam(List<Picture> pictureList, String nameRule) {
        if (CollUtil.isEmpty(pictureList)) {
            return;
        }
        if (StrUtil.isBlank(nameRule)){
            return;
        }
        int count = 1;
        for (Picture picture : pictureList) {
            String newName = nameRule.replaceAll("\\{序号}", String.valueOf(count++));
            picture.setName(newName);
        }
    }
}


