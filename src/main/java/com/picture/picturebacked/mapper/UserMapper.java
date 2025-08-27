package com.picture.picturebacked.mapper;

import com.picture.picturebacked.model.entity.User;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
* @author zhang
* @description 针对表【user(用户)】的数据库操作Mapper
* @createDate 2025-04-23 14:50:43
* @Entity generator.domain.User
*/
public interface UserMapper extends BaseMapper<User> {
    
    /**
     * 根据用户账号查询已被逻辑删除的用户
     * @param userAccount 用户账号
     * @return 用户对象
     */
    @Select("SELECT * FROM user WHERE userAccount = #{userAccount} AND isDelete = 1")
    User selectLogicDeletedByUserAccount(@Param("userAccount") String userAccount);
    
    /**
     * 物理删除用户（忽略逻辑删除标记）
     * @param userAccount 用户账号
     * @return 影响行数
     */
    @Delete("DELETE FROM user WHERE userAccount = #{userAccount}")
    int deletePhysicallyByUserAccount(@Param("userAccount") String userAccount);
}




