package com.picture.picturebacked.service.impl;

import cn.hutool.core.util.ObjUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.picture.picturebacked.constant.UserConstant;
import com.picture.picturebacked.exception.BusinessException;
import com.picture.picturebacked.exception.ErrorCode;
import com.picture.picturebacked.exception.ThrowUtils;
import com.picture.picturebacked.model.dto.space.analyze.*;
import com.picture.picturebacked.model.entity.Picture;
import com.picture.picturebacked.model.entity.Space;
import com.picture.picturebacked.model.entity.User;
import com.picture.picturebacked.model.enums.UserRoleEnum;
import com.picture.picturebacked.model.vo.space.*;
import com.picture.picturebacked.service.PictureService;
import com.picture.picturebacked.service.SpaceAnalyzeService;
import com.picture.picturebacked.service.SpaceService;
import com.picture.picturebacked.service.UserService;
import org.springframework.stereotype.Service;
import javax.annotation.Resource;
import java.util.*;
import java.util.stream.Collectors;


@Service
public class SpaceAnalyzeServiceImpl implements SpaceAnalyzeService {

    @Resource
    private UserService userService;

    @Resource
    private SpaceService spaceService;

    @Resource
    private PictureService pictureService;

    /**
     * 校验权限
     */
    public void checkAuth(SpaceAnalyzeRequest request, User loginUser) {
        Long spaceId = request.getSpaceId();
        if (request.isQueryPublic() || request.isQueryAll()) {
            // 公共图库或全空间，仅管理员可用
            if (!UserRoleEnum.ADMIN.getValue().equals(loginUser.getUserRole())) {
                throw new BusinessException(ErrorCode.NO_AUTH_ERROR, "无权限");
            }
        } else {
            // 私有图库，判断是否是本人或管理员
            Space space = spaceService.getById(spaceId);
            if (space == null) {
                // 空间不存在
                throw new BusinessException(ErrorCode.NOT_FOUND_ERROR);
            }
            if (!space.getUserId().equals(loginUser.getId()) && !UserRoleEnum.ADMIN.getValue().equals(loginUser.getUserRole())) {
                throw new BusinessException(ErrorCode.NO_AUTH_ERROR, "无权限");
            }
        }
    }


    private static void fillAnalyzeQueryWrapper(SpaceAnalyzeRequest spaceAnalyzeRequest, QueryWrapper<Picture> queryWrapper) {
        if (spaceAnalyzeRequest.isQueryAll()) {
            return;
        }
        if (spaceAnalyzeRequest.isQueryPublic()) {
            queryWrapper.isNull("spaceId");
            return;
        }
        Long spaceId = spaceAnalyzeRequest.getSpaceId();
        if (spaceId != null) {
            queryWrapper.eq("spaceId", spaceId);
            return;
        }
        throw new BusinessException(ErrorCode.PARAMS_ERROR, "未指定查询范围");
    }


    /**
     * 空间资源分析
     */
    @Override
    public SpaceUsingAnalyseResponse spaceUsingAnalyse(SpaceUsingAnalyseRequest request, User loginUser) {
        SpaceUsingAnalyseResponse response = new SpaceUsingAnalyseResponse();
        // 公共图库或者全空间，仅管理员可用
        boolean isAdmin = userService.isAdmin(loginUser);
        // 根据条件查询数据库
        QueryWrapper<Picture> queryWrapper = new QueryWrapper<>();
        fillAnalyzeQueryWrapper(request, queryWrapper);
        List<Picture> pictureList = pictureService.list(queryWrapper);
        Long usedCount = (long) pictureList.size();
        // 计算空间使用大小
        Long usedSize = 0L;
        for (Picture picture : pictureList) {
            usedSize += picture.getPicSize();
        }
        response.setUsedCount(usedCount);
        response.setUsedSize(usedSize);
        // 公共图库或者是全图库
        if (request.isQueryAll() || request.isQueryPublic()) {
            if (!isAdmin) {
                throw new BusinessException(ErrorCode.NO_AUTH_ERROR, "无权限");
            }
            // 公共图库无上限，无比例
            response.setMaxCount(null);
            response.setMaxSize(null);
            response.setCountUsageRatio(null);
            response.setSizeUsageRatio(null);
        } else {
            Space space = spaceService.getById(request.getSpaceId());
            if (space == null) {
                throw new BusinessException(ErrorCode.NOT_FOUND_ERROR, "空间不存在");
            }
            // 判断是否是本人或管理员
            if (!space.getUserId().equals(loginUser.getId()) && !isAdmin) {
                throw new BusinessException(ErrorCode.NO_AUTH_ERROR, "无权限");
            }
            response.setMaxCount(space.getMaxCount());
            response.setMaxSize(space.getMaxSize());
            response.setCountUsageRatio(usedCount / (double) space.getMaxCount());
            response.setSizeUsageRatio(usedSize / (double) space.getMaxSize());
        }
        return response;
    }

    /**
     * 空间图片分类
     */
    @Override
    public List<SpaceCategoryAnalyzeResponse> spaceCategoryAnalyze(SpaceCategoryAnalyzeRequest spaceCategoryAnalyzeRequest, User loginUser) {
        checkAuth(spaceCategoryAnalyzeRequest, loginUser);
        List<SpaceCategoryAnalyzeResponse> responses = new ArrayList<>();
        QueryWrapper<Picture> queryWrapper = new QueryWrapper<>();
        fillAnalyzeQueryWrapper(spaceCategoryAnalyzeRequest, queryWrapper);
        // 查询条件
        queryWrapper.select("category", "count(*) as count", "sum(picSize) as totalSize")
                .groupBy("category");
       pictureService.getBaseMapper().selectMaps(queryWrapper)
               .forEach(map -> {
                   SpaceCategoryAnalyzeResponse response = new SpaceCategoryAnalyzeResponse();
                   if (map.get("category") != null) {
                       response.setCategory(map.get("category").toString());
                   } else {
                       response.setCategory("未分类");
                   }
                   response.setCount(Long.parseLong(map.get("count").toString()));
                   response.setTotalSize(Long.parseLong(map.get("totalSize").toString()));
                   responses.add(response);
               });
        return responses;
    }
    /**
     * 获取空间图片标签
     */
    @Override
    public List<SpaceTagAnalyzeResponse> spaceTagAnalyze(SpaceTagAnalyzeRequest spaceTagAnalyzeRequest, User loginUser) {
        // 检查权限
        checkAuth(spaceTagAnalyzeRequest, loginUser);
        // 构造查询条件
        QueryWrapper<Picture> queryWrapper = new QueryWrapper<>();
        fillAnalyzeQueryWrapper(spaceTagAnalyzeRequest, queryWrapper);
        // 按照标签分类，并统计标签数量，按照使用次数降序排列
        queryWrapper.select("tags");
        List<String> tagJsonList = pictureService.getBaseMapper().selectObjs(queryWrapper)
                .stream()
                .filter(ObjUtil::isNotNull)
                .map(ObjUtil::toString)
                .collect(Collectors.toList());
        return getSpaceTagAnalyzeResponses(tagJsonList);
    }

    /**
     * 获取空间图片大小
     */
    @Override
    public List<SpaceSizeAnalyzeResponse> spaceSizeAnalyze(SpaceSizeAnalyzeRequest spaceSizeAnalyzeRequest, User loginUser) {
        ThrowUtils.throwIf(spaceSizeAnalyzeRequest == null, ErrorCode.PARAMS_ERROR);
        // 检查权限
        checkAuth(spaceSizeAnalyzeRequest, loginUser);

        // 构造查询条件
        QueryWrapper<Picture> queryWrapper = new QueryWrapper<>();
        fillAnalyzeQueryWrapper(spaceSizeAnalyzeRequest, queryWrapper);

        // 查询所有符合条件的图片大小
        queryWrapper.select("picSize");
        List<Long> picSizes = pictureService.getBaseMapper().selectObjs(queryWrapper)
                .stream()
                .map(size -> ((Number) size).longValue())
                .collect(Collectors.toList());

        // 定义分段范围，注意使用有序 Map
        Map<String, Long> sizeRanges = new LinkedHashMap<>();
        sizeRanges.put("<100KB", picSizes.stream().filter(size -> size < 100 * 1024).count());
        sizeRanges.put("100KB-500KB", picSizes.stream().filter(size -> size >= 100 * 1024 && size < 500 * 1024).count());
        sizeRanges.put("500KB-1MB", picSizes.stream().filter(size -> size >= 500 * 1024 && size < 1 * 1024 * 1024).count());
        sizeRanges.put(">1MB", picSizes.stream().filter(size -> size >= 1 * 1024 * 1024).count());
        // 转换为响应对象
        return sizeRanges.entrySet().stream()
                .map(entry -> new SpaceSizeAnalyzeResponse(entry.getKey(), entry.getValue()))
                .collect(Collectors.toList());
    }


    /**
     * 空间用户图片上传情况
     */
    @Override
    public List<SpaceUserAnalyzeResponse> spaceUserAnalyze(SpaceUserAnalyzeRequest spaceUserAnalyzeRequest, User loginUser) {
        ThrowUtils.throwIf(spaceUserAnalyzeRequest == null, ErrorCode.PARAMS_ERROR);
        // 检查权限
        checkAuth(spaceUserAnalyzeRequest, loginUser);

        // 构造查询条件
        QueryWrapper<Picture> queryWrapper = new QueryWrapper<>();
        Long userId = spaceUserAnalyzeRequest.getUserId();
        queryWrapper.eq(ObjUtil.isNotNull(userId), "userId", userId);
        fillAnalyzeQueryWrapper(spaceUserAnalyzeRequest, queryWrapper);

        // 分析维度：每日、每周、每月
        String timeDimension = spaceUserAnalyzeRequest.getTimeDimension();
        switch (timeDimension) {
            case "day":
                queryWrapper.select("DATE_FORMAT(createTime, '%Y-%m-%d') AS period", "COUNT(*) AS count");
                break;
            case "week":
                queryWrapper.select("YEARWEEK(createTime) AS period", "COUNT(*) AS count");
                break;
            case "month":
                queryWrapper.select("DATE_FORMAT(createTime, '%Y-%m') AS period", "COUNT(*) AS count");
                break;
            default:
                throw new BusinessException(ErrorCode.PARAMS_ERROR, "不支持的时间维度");
        }

        // 分组和排序
        queryWrapper.groupBy("period").orderByAsc("period");

        // 查询结果并转换
        List<Map<String, Object>> queryResult = pictureService.getBaseMapper().selectMaps(queryWrapper);
        return queryResult.stream()
                .map(result -> {
                    String period = result.get("period").toString();
                    Long count = ((Number) result.get("count")).longValue();
                    return new SpaceUserAnalyzeResponse(period, count);
                })
                .collect(Collectors.toList());
    }

    /**
     * 获取空间使用排名
     */
    @Override
    public List<Space> getSpaceRankAnalyze(SpaceRankAnalyzeRequest spaceRankAnalyzeRequest, User loginUser) {
        // 仅管理员可查看空间排行
        if (!userService.isAdmin(loginUser)) {
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR);
        }
        // 查询排名前N的空间
        QueryWrapper<Space> queryWrapper = new QueryWrapper<>();
        queryWrapper.select("id", "spaceName", "totalCount", "totalSize")
                .orderByDesc("totalCount")
                .last("LIMIT " + spaceRankAnalyzeRequest.getTopN());
        return spaceService.list(queryWrapper);
    }


    private static List<SpaceTagAnalyzeResponse> getSpaceTagAnalyzeResponses(List<String> tagJsonList) {
        Map<String, Long> tagCountMap = new HashMap<>();
        for (String tagJson : tagJsonList) {
            List<String> tags = JSONUtil.toList(tagJson, String.class);
            tags.forEach(tag -> {
                if (!tagCountMap.containsKey(tag)) {
                    tagCountMap.put(tag, 1L);
                } else {
                    tagCountMap.put(tag, tagCountMap.get(tag) + 1);
                }
            });
        }
        // 转换为响应对象
        List<SpaceTagAnalyzeResponse> responses = new ArrayList<>();
        for (Map.Entry<String, Long> entry : tagCountMap.entrySet()) {
            SpaceTagAnalyzeResponse response = new SpaceTagAnalyzeResponse();
            response.setTagName(entry.getKey());
            response.setTagCount(entry.getValue());
            responses.add(response);
        }
        return responses;
    }
}
