package com.forum.forumbackend.common.context;

import com.forum.forumbackend.common.exception.BusinessException;

/**
 * 当前登录用户上下文（ThreadLocal）。拦截器写入，请求结束清理。
 */
public final class UserContext {

    private static final ThreadLocal<LoginUser> HOLDER = new ThreadLocal<>();

    private UserContext() {
    }

    public static void set(LoginUser loginUser) {
        HOLDER.set(loginUser);
    }

    public static LoginUser get() {
        return HOLDER.get();
    }

    public static void clear() {
        HOLDER.remove();
    }

    public static LoginUser require() {
        LoginUser loginUser = HOLDER.get();
        if (loginUser == null) {
            throw new BusinessException(401, "未登录或登录已过期");
        }
        return loginUser;
    }

    public static Long userId() {
        return require().getUserId();
    }
}
