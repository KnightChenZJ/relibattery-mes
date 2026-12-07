package com.relibattery.mes.controller;

import com.relibattery.mes.common.ApiResponse;
import com.relibattery.mes.common.BizException;
import com.relibattery.mes.common.PasswordUtil;
import com.relibattery.mes.entity.SysUser;
import com.relibattery.mes.repository.SysUserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final SysUserRepository userRepository;

    @GetMapping
    public ApiResponse<List<SysUser>> list() {
        return ApiResponse.ok(userRepository.findAll());
    }

    @PostMapping
    public ApiResponse<SysUser> save(@RequestBody SysUser req) {
        if (req.getUsername() == null || req.getUsername().isBlank()) {
            throw new BizException("用户名不能为空");
        }
        SysUser user;
        if (req.getId() != null) {
            user = userRepository.findById(req.getId()).orElseThrow(() -> new BizException("用户不存在"));
            if (req.getPassword() != null && !req.getPassword().isBlank()) {
                user.setPassword(PasswordUtil.hash(req.getPassword()));
            }
        } else {
            if (userRepository.countByUsername(req.getUsername()) > 0) {
                throw new BizException("用户名已存在");
            }
            user = new SysUser();
            user.setUsername(req.getUsername());
            user.setPassword(PasswordUtil.hash(
                    req.getPassword() == null || req.getPassword().isBlank() ? "123456" : req.getPassword()));
        }
        if (req.getRealName() != null) {
            user.setRealName(req.getRealName());
        }
        if (req.getRole() != null) {
            user.setRole(req.getRole());
        }
        if (req.getDept() != null) {
            user.setDept(req.getDept());
        }
        if (req.getPhone() != null) {
            user.setPhone(req.getPhone());
        }
        if (req.getStatus() != null) {
            user.setStatus(req.getStatus());
        }
        return ApiResponse.ok(userRepository.save(user));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        userRepository.deleteById(id);
        return ApiResponse.ok();
    }
}
