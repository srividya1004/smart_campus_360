package com.smartcampus.dto;

import com.smartcampus.entity.Role;
import com.smartcampus.entity.User;

public class UserProfileDto {

    private Long id;
    private String username;
    private String fullName;
    private String email;
    private Role role;
    private String department;

    public UserProfileDto() {
    }

    public UserProfileDto(Long id, String username, String fullName, String email, Role role) {
        this(id, username, fullName, email, role, null);
    }

    public UserProfileDto(Long id, String username, String fullName, String email, Role role, String department) {
        this.id = id;
        this.username = username;
        this.fullName = fullName;
        this.email = email;
        this.role = role;
        this.department = department;
    }

    public static UserProfileDto fromEntity(User user) {
        return new UserProfileDto(
                user.getId(),
                user.getUsername(),
                user.getFullName(),
                user.getEmail(),
                user.getRole(),
                user.getDepartment()
        );
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role;
    }

    public String getDepartment() {
        return department;
    }

    public void setDepartment(String department) {
        this.department = department;
    }
}
