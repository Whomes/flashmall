package com.flashmall.user.service;

import com.flashmall.common.core.constant.RedisKeys;
import com.flashmall.common.core.result.BusinessException;
import com.flashmall.common.core.util.SnowflakeUtil;
import com.flashmall.common.redis.service.RedisService;
import com.flashmall.user.entity.User;
import com.flashmall.user.mapper.UserMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.util.DigestUtils;
import org.springframework.web.bind.annotation.*;

import jakarta.annotation.Resource;
import jakarta.annotation.PostConstruct;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * 用户服务
 * 核心功能：注册 / 登录 / JWT Token 发放
 */
@Slf4j
@Service
public class UserService {

    @Resource
    private UserMapper userMapper;

    @Resource
    private RedisService redisService;

    /**
     * 用户注册
     */
    public Map<String, Object> register(String username, String password, String phone) {
        // 检查用户名是否已存在
        User exist = userMapper.selectByUsername(username);
        if (exist != null) {
            throw BusinessException.of(2001, "用户名已存在");
        }

        // 创建用户
        User user = new User();
        user.setUsername(username);
        user.setPassword(md5(password));
        user.setPhone(phone);
        user.setStatus(1);
        user.setScore(1000); // 初始积分 1000
        userMapper.insert(user);

        log.info("[用户] 注册成功: username={}, userId={}", username, user.getId());
        return buildLoginResult(user);
    }

    /**
     * 用户登录
     */
    public Map<String, Object> login(String username, String password) {
        User user = userMapper.selectByUsername(username);
        if (user == null) {
            throw BusinessException.of(2002, "用户不存在");
        }
        if (!user.getPassword().equals(md5(password))) {
            throw BusinessException.of(2003, "密码错误");
        }
        if (user.getStatus() == 0) {
            throw BusinessException.of(2004, "账号已被禁用");
        }

        log.info("[用户] 登录成功: username={}, userId={}", username, user.getId());
        return buildLoginResult(user);
    }

    /**
     * 构建登录结果（生成 JWT Token）
     */
    public Map<String, Object> buildLoginResult(User user) {
        String token = user.getId() + "_" + user.getUsername();
        // 简化版 Token：实际使用 JWT 库生成带签名和过期时间的 Token
        // Token 格式：Base64(userId + username + sign)
        String sign = DigestUtils.md5DigestAsHex(
                (user.getId() + "_" + user.getUsername() + "_flashmall_secret")
                        .getBytes(StandardCharsets.UTF_8));
        String jwtToken = user.getId() + "_" + user.getUsername() + "." + sign;

        // 缓存 Token 到 Redis
        String sessionKey = RedisKeys.userSession(user.getId());
        redisService.set(sessionKey, jwtToken, 24L, TimeUnit.HOURS);

        Map<String, Object> result = new HashMap<>();
        result.put("userId", user.getId());
        result.put("username", user.getUsername());
        result.put("token", jwtToken);
        result.put("score", user.getScore());
        return result;
    }

    /**
     * 扣减用户积分（订单服务调用）
     */
    public boolean deductScore(Long userId, int score) {
        User user = userMapper.selectById(userId);
        if (user == null || user.getScore() < score) {
            return false;
        }
        int newScore = user.getScore() - score;
        userMapper.updateScore(userId, newScore);
        log.info("[积分] 扣减积分 userId={}, score={}, 剩余={}", userId, score, newScore);
        return true;
    }

    /**
     * 增加用户积分（退款/活动奖励）
     */
    public void addScore(Long userId, int score) {
        userMapper.addScore(userId, score);
        log.info("[积分] 增加积分 userId={}, score={}", userId, score);
    }

    /**
     * 获取用户信息
     */
    public User getUserInfo(Long userId) {
        return userMapper.selectById(userId);
    }

    private String md5(String text) {
        return DigestUtils.md5DigestAsHex(("flashmall_salt_" + text).getBytes(StandardCharsets.UTF_8));
    }
}
