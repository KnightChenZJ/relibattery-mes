package com.relibattery.mes.entity;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * 系统用户（对应报告 6.2 运营组织方案中的部门岗位）。
 */
@Getter
@Setter
@Entity
@Table(name = "sys_user", uniqueConstraints = @UniqueConstraint(columnNames = "username"))
public class SysUser {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 50)
    private String username;

    @JsonIgnore
    @Column(nullable = false, length = 128)
    private String password;

    @Column(name = "real_name", length = 50)
    private String realName;

    /** 角色：管理员 / 生产 / 质量 */
    @Column(length = 20)
    private String role;

    @Column(length = 50)
    private String dept;

    @Column(length = 20)
    private String phone;

    /** 1 启用 0 停用 */
    private Integer status = 1;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Column(name = "created_at")
    private LocalDateTime createdAt = LocalDateTime.now();
}
