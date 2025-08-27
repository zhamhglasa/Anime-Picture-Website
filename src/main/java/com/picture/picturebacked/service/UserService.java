package com.picture.picturebacked.service;


import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.picture.picturebacked.model.dto.user.UserAvatarUploadRequest;
import com.picture.picturebacked.model.entity.User;
import com.baomidou.mybatisplus.extension.service.IService;
import com.picture.picturebacked.model.dto.user.UserLoginRequest;
import com.picture.picturebacked.model.dto.user.UserQueryRequest;
import com.picture.picturebacked.model.dto.user.UserRegisterRequest;
import com.picture.picturebacked.model.vo.picture.PictureVO;
import com.picture.picturebacked.model.vo.user.LoginUserVO;
import com.picture.picturebacked.model.vo.user.UserVO;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletRequest;
import java.util.List;

/**
* @author zhang
* @description 针对表【user(用户)】的数据库操作Service
* @createDate 2025-04-23 14:50:43
*/
public interface UserService extends IService<User> {

    /**
     * 用户注册
     * @param userRegisterRequest
     * @return
     */
    long userRegister(UserRegisterRequest userRegisterRequest);

    /**
     * 用户登录
     * @param userLoginRequest
     * @return
     */
    LoginUserVO userLogin(UserLoginRequest userLoginRequest, HttpServletRequest request);

    /**
     * 获取当前登录用户
     * @param request
     * @return
     */
    User getLoginUser(HttpServletRequest request);

    /**
     * 用户注销
     * @param request
     * @return
     */
    boolean userLogout(HttpServletRequest request);

    /**
     * 获取用户
     * @param user
     * @return
     */
    UserVO getUserVO(User user);

    /**
     * 获取用户列表
     * @param records
     * @return
     */
    List<UserVO> getUserVOList(List<User> records);

    /**
     * 加密
     * @param defaultPassword
     * @return
     */
    String getEncryptPassword(String defaultPassword);

    /**
     * 构造查询条件
     * @param userQueryRequest
     * @return
     */
    Wrapper<User> getQueryWrapper(UserQueryRequest userQueryRequest);

    /**
     * 是否为管理员
     *
     * @param user
     * @return
     */
    boolean isAdmin(User user);



}
