package com.relibattery.mes.controller;

import com.relibattery.mes.common.ApiResponse;
import com.relibattery.mes.common.BizException;
import com.relibattery.mes.common.PasswordUtil;
import com.relibattery.mes.dto.LoginRequest;
import com.relibattery.mes.entity.SysUser;
import com.relibattery.mes.repository.SysUserRepository;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final SysUserRepository userRepository;

    @PostMapping("/login")
    public ApiResponse<Map<String, Object>> login(@Valid @RequestBody LoginRequest req, HttpSession session) {
        SysUser user = userRepository.findByUsername(req.getUsername())
                .orElseThrow(() -> new BizException("用户名或密码错误"));
        if (!PasswordUtil.hash(req.getPassword()).equals(user.getPassword())) {
            throw new BizException("用户名或密码错误");
        }
        if (user.getStatus() != null && user.getStatus() == 0) {
            throw new BizException("该账号已停用");
        }
        session.setAttribute("loginUser", user);
        return ApiResponse.ok(toInfo(user));
    }

    @PostMapping("/logout")
    public ApiResponse<Void> logout(HttpSession session) {
        session.invalidate();
        return ApiResponse.ok();
    }

    @GetMapping("/current")
    public ApiResponse<Map<String, Object>> current(HttpSession session) {
        SysUser user = (SysUser) session.getAttribute("loginUser");
        if (user == null) {
            throw new BizException(401, "未登录");
        }
        return ApiResponse.ok(toInfo(user));
    }

    private Map<String, Object> toInfo(SysUser user) {
        Map<String, Object> map = new HashMap<>();
        map.put("id", user.getId());
        map.put("username", user.getUsername());
        map.put("realName", user.getRealName());
        map.put("role", user.getRole());
        map.put("dept", user.getDept());
        return map;
    }
}
