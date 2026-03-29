package com.flashmall.user.controller;

import com.flashmall.common.core.result.Result;
import com.flashmall.user.entity.User;
import com.flashmall.user.service.UserService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import jakarta.annotation.Resource;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/user")
public class UserController {

    @Resource
    private UserService userService;

    @PostMapping("/register")
    public Result<Map<String, Object>> register(@RequestBody RegisterRequest request) {
        return Result.ok(userService.register(request.getUsername(), request.getPassword(), request.getPhone()));
    }

    @PostMapping("/login")
    public Result<Map<String, Object>> login(@RequestBody LoginRequest request) {
        return Result.ok(userService.login(request.getUsername(), request.getPassword()));
    }

    @GetMapping("/info/{userId}")
    public Result<User> getUserInfo(@PathVariable Long userId) {
        return Result.ok(userService.getUserInfo(userId));
    }

    @PostMapping("/score/deduct")
    public Result<Void> deductScore(@RequestParam Long userId, @RequestParam Integer score) {
        boolean success = userService.deductScore(userId, score);
        return success ? Result.ok() : Result.fail(4001, "积分不足");
    }
}

@lombok.Data
class RegisterRequest { private String username; private String password; private String phone; }
@lombok.Data
class LoginRequest { private String username; private String password; }
