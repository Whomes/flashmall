package com.flashmall.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.flashmall.user.entity.User;
import org.apache.ibatis.annotations.*;

@Mapper
public interface UserMapper extends BaseMapper<User> {

    @Select("SELECT * FROM t_user WHERE username = #{username} AND deleted = 0")
    User selectByUsername(@Param("username") String username);

    @Update("UPDATE t_user SET score = #{score}, update_time = NOW() WHERE id = #{userId}")
    void updateScore(@Param("userId") Long userId, @Param("score") int score);

    @Update("UPDATE t_user SET score = score + #{score}, update_time = NOW() WHERE id = #{userId}")
    void addScore(@Param("userId") Long userId, @Param("score") int score);
}
