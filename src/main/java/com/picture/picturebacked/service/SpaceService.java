package com.picture.picturebacked.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.picture.picturebacked.model.dto.space.SpaceAddRequest;
import com.picture.picturebacked.model.dto.space.SpaceQueryRequest;
import com.picture.picturebacked.model.entity.Space;
import com.baomidou.mybatisplus.extension.service.IService;
import com.picture.picturebacked.model.entity.User;
import com.picture.picturebacked.model.vo.space.SpaceVO;

import javax.servlet.http.HttpServletRequest;

/**
* @author zhang
* @description 针对表【space(空间)】的数据库操作Service
* @createDate 2025-05-09 14:35:17
*/
public interface SpaceService extends IService<Space> {
    
    /**
     * 将查询请求封装成queryWrapper对象
     */
    QueryWrapper<Space> getQueryWrapper(SpaceQueryRequest spaceQueryRequest);

    /**
     * 封装单个空间信息
     */
    SpaceVO getSpaceVO(Space space, HttpServletRequest request);

    /**
     * 分页获取空间(封装类)
     */
    Page<SpaceVO> getSpaceVOPage(Page<Space> spacePage, HttpServletRequest request);



    /**
     * 校验空间信息
     */
    void validSpace(Space space, boolean add);

    /**
     * 根据空间等级自动填充限额
     * @param space
     */
    void fillSpaceBySpaceLevel(Space space);

    /**
     * 创建空间
     * @param spaceAddRequest
     * @param loginUser
     * @return
     */
    Long addSpace(SpaceAddRequest spaceAddRequest, User loginUser);
}
