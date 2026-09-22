package com.forum.forumbackend.common.context;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class LoginUser {
    private Long userId;
    private String nickname;
    private String role;
    public boolean isAdmin() {
        return "ADMIN".equalsIgnoreCase(role);
    }
}
