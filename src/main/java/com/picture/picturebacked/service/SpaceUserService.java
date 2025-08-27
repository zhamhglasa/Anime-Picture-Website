package com.picture.picturebacked.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.picture.picturebacked.model.dto.spaceuser.SpaceUserAddRequest;
import com.picture.picturebacked.model.dto.spaceuser.SpaceUserQueryRequest;
import com.picture.picturebacked.model.entity.SpaceUser;
import com.baomidou.mybatisplus.extension.service.IService;
import com.picture.picturebacked.model.vo.space.SpaceUserVO;

import javax.servlet.http.HttpServletRequest;
import java.util.List;

/**
* @author zhang
* @description 针对表【space_user(空间用户关联)】的数据库操作Service
* @createDate 2025-07-18 17:11:02
*/
public interface SpaceUserService extends IService<SpaceUser> {

    long addSpaceUser(SpaceUserAddRequest spaceUserAddRequest);

    void validSpaceUser(SpaceUser spaceUser, boolean add);

    QueryWrapper<SpaceUser> getQueryWrapper(SpaceUserQueryRequest spaceUserQueryRequest);

    SpaceUserVO getSpaceUserVO(SpaceUser spaceUser, HttpServletRequest request);

    List<SpaceUserVO> getSpaceUserVOList(List<SpaceUser> spaceUserList);
}
