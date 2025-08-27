package com.picture.picturebacked.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.picture.picturebacked.exception.BusinessException;
import com.picture.picturebacked.exception.ErrorCode;
import com.picture.picturebacked.exception.ThrowUtils;
import com.picture.picturebacked.model.dto.space.SpaceAddRequest;
import com.picture.picturebacked.model.dto.space.SpaceQueryRequest;
import com.picture.picturebacked.model.entity.Space;
import com.picture.picturebacked.model.entity.SpaceUser;
import com.picture.picturebacked.model.entity.User;
import com.picture.picturebacked.model.enums.SpaceLevelEnum;
import com.picture.picturebacked.model.enums.SpaceRoleEnum;
import com.picture.picturebacked.model.enums.SpaceTypeEnum;
import com.picture.picturebacked.model.enums.UserRoleEnum;
import com.picture.picturebacked.model.vo.space.SpaceVO;
import com.picture.picturebacked.model.vo.user.UserVO;
import com.picture.picturebacked.service.SpaceService;
import com.picture.picturebacked.mapper.SpaceMapper;
import com.picture.picturebacked.service.SpaceUserService;
import com.picture.picturebacked.service.UserService;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
* @author zhang
* @description 针对表【space(空间)】的数据库操作Service实现
* @createDate 2025-05-09 14:35:17
*/
@Service
public class SpaceServiceImpl extends ServiceImpl<SpaceMapper, Space>
    implements SpaceService{

    @Resource
    private UserService userService;
    @Resource
    private TransactionTemplate transactionTemplate;
    @Resource
    private RedissonClient redissonClient;
    @Resource
    private SpaceUserService spaceUserService;

    /**
     * 创建空间
     * @param spaceAddRequest
     * @param loginUser
     * @return
     */
    @Override
    public Long addSpace(SpaceAddRequest spaceAddRequest, User loginUser) {
        // 填充参数默认值
        Space space = new Space();
        BeanUtil.copyProperties(spaceAddRequest, space);
        Long userId = loginUser.getId();
        space.setUserId(userId);
        if (space.getSpaceName() == null) {
            space.setSpaceName("默认空间");
        }
        if (space.getSpaceLevel() == null) {
            space.setSpaceLevel(SpaceLevelEnum.COMMON.getValue());
        }
        if (space.getSpaceType() == null) {
            space.setSpaceType(SpaceTypeEnum.PRIVATE.getValue());
        }
        this.fillSpaceBySpaceLevel(space);
        // 参数校验
        this.validSpace(space, true);
        // 校验权限，非管理员用户只能创建普通空间
        if (SpaceLevelEnum.COMMON.getValue() != space.getSpaceLevel() && !loginUser.getUserRole().equals(UserRoleEnum.ADMIN.getValue())) {
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR);
        }
        String userLock = String.valueOf(loginUser.getId());
        // 创建空间
        Long newSpaceId;
        // 创建锁对象
        RLock rlock = redissonClient.getLock("space:add:" + userLock);
        try {
            // 获取锁对象
            boolean isLock = rlock.tryLock(3, 10, TimeUnit.SECONDS);
            // 加锁失败，抛出异常
            if (!isLock) {
                throw new BusinessException(ErrorCode.OPERATION_ERROR, "请勿重复创建空间");
            }
            newSpaceId = transactionTemplate.execute(status -> {
                // 判断用户是否已经创建空间
                boolean exists = this.lambdaQuery().eq(Space::getUserId, loginUser.getId())
                        .eq(Space::getSpaceType, space.getSpaceType())
                        .exists();
                if (exists) {
                    throw new BusinessException(ErrorCode.OPERATION_ERROR, "一个用户只能有一个空间");
                }
                boolean result = this.save(space);
                if (!result) {
                    throw new BusinessException(ErrorCode.OPERATION_ERROR, "创建空间失败");
                }
                // 如果是团队空间，关联新增团队成员记录
                if (SpaceTypeEnum.TEAM.getValue() == spaceAddRequest.getSpaceType()) {
                    SpaceUser spaceUser = new SpaceUser();
                    spaceUser.setSpaceId(space.getId());
                    spaceUser.setUserId(userId);
                    spaceUser.setSpaceRole(SpaceRoleEnum.ADMIN.getValue());
                    result = spaceUserService.save(spaceUser);
                    ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR, "创建团队成员记录失败");
                }
                return space.getId();
            });
        } catch (InterruptedException e) {
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "系统异常" + e);
        } finally {
            // 释放锁
            rlock.unlock();
        }
        return newSpaceId;
    }
    /**
     * 检验空间参数
     * @param space
     * @param add true 添加 false 更新
     */
    @Override
    public void validSpace(Space space, boolean add) {
        String spaceName = space.getSpaceName();
        Integer spaceLevel = space.getSpaceLevel();
        Integer spaceType = space.getSpaceType();
        // 添加空间校验
        if (add) {
            ThrowUtils.throwIf(StrUtil.isBlank(spaceName), ErrorCode.PARAMS_ERROR, "空间名不能为空");
            ThrowUtils.throwIf(spaceLevel == null, ErrorCode.PARAMS_ERROR, "空间等级不能为空");
            ThrowUtils.throwIf(spaceType == null, ErrorCode.PARAMS_ERROR, "空间类型不能为空");
        }
        // 更新空间校验
        if (spaceName.length() > 20) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "空间名长度不能超过20个字符");
        }
        SpaceLevelEnum spaceLevelEnum = SpaceLevelEnum.getEnumByValue(spaceLevel);
        if (spaceLevelEnum == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "空间等级不存在");
        }
    }

    /**
     * 获取空间查询条件
     * @param spaceQueryRequest
     * @return
     */
    @Override
    public QueryWrapper<Space> getQueryWrapper(SpaceQueryRequest spaceQueryRequest) {
        QueryWrapper<Space> queryWrapper = new QueryWrapper<>();
        if (spaceQueryRequest == null) {
            return queryWrapper;
        }
        Long id = spaceQueryRequest.getId();
        Long userId = spaceQueryRequest.getUserId();
        String spaceName = spaceQueryRequest.getSpaceName();
        Integer spaceLevel = spaceQueryRequest.getSpaceLevel();
        int current = spaceQueryRequest.getCurrent();
        int pageSize = spaceQueryRequest.getPageSize();
        String sortField = spaceQueryRequest.getSortField();
        String sortOrder = spaceQueryRequest.getSortOrder();
        Integer spaceType = spaceQueryRequest.getSpaceType();
        queryWrapper.eq(id != null, "id", id);
        queryWrapper.like(StrUtil.isNotBlank(spaceName), "spaceName", spaceName);
        queryWrapper.eq(spaceLevel != null, "spaceLevel", spaceLevel);
        queryWrapper.eq(userId != null, "userId", userId);
        queryWrapper.eq(spaceType != null, "spaceType", spaceType);
//        queryWrapper.ge(current > 0, "current", current);
//        queryWrapper.ge(pageSize > 0, "pageSize", pageSize);
        // 排序
        queryWrapper.orderBy(StrUtil.isNotBlank(sortField), sortOrder.equals("ascend"), sortField);
        return queryWrapper;
    }

    /**
     * 封装单个空间信息
     */
    @Override
    public SpaceVO getSpaceVO(Space space, HttpServletRequest request) {
        SpaceVO spaceVO = SpaceVO.objToVo(space);
        User loginUser = userService.getLoginUser(request);
        UserVO userVO = userService.getUserVO(loginUser);
        spaceVO.setUser(userVO);
        return spaceVO;
    }

    /**
     * 分页获取空间(封装类)
     */
    @Override
    public Page<SpaceVO> getSpaceVOPage(Page<Space> spacePage, HttpServletRequest request) {
        List<Space> spaceList = spacePage.getRecords();
        Page<SpaceVO> spaceVOPage = new Page<>(spacePage.getCurrent(), spacePage.getSize(), spacePage.getTotal());
        if (CollUtil.isEmpty(spaceList)) {
            return spaceVOPage;
        }
        List<SpaceVO> spaceVOList = new ArrayList<>();
        spaceList.forEach(space -> {
            spaceVOList.add(SpaceVO.objToVo(space));
        });
        // 查询关联用户信息
        Set<Long> userIdSet = spaceList.stream().map(Space::getUserId).collect(Collectors.toSet());
        Map<Long, List<User>> userIdUserListMap = userService.listByIds(userIdSet).stream()
                .collect(Collectors.groupingBy(User::getId));
        // 填充信息
        spaceVOList.forEach(spaceVO -> {
            Long userId = spaceVO.getUserId();
            User user = null;
            if (userIdUserListMap.containsKey(userId)) {
                user = userIdUserListMap.get(userId).get(0);
                spaceVO.setUser(userService.getUserVO(user));
            }
        });
        spaceVOPage.setRecords(spaceVOList);
        return spaceVOPage;
    }

    /**
     * 根据空间级别，自动填充限额
     * @param space
     */
    @Override
    public void fillSpaceBySpaceLevel(Space space) {
        // 根据空间级别，自动填充限额
        SpaceLevelEnum spaceLevelEnum = SpaceLevelEnum.getEnumByValue(space.getSpaceLevel());
        if (spaceLevelEnum != null) {
            long maxSize = spaceLevelEnum.getMaxSize();
            if (space.getMaxSize() == null) {
                space.setMaxSize(maxSize);
            }
            long maxCount = spaceLevelEnum.getMaxCount();
            if (space.getMaxCount() == null) {
                space.setMaxCount(maxCount);
            }
        }
    }

}




