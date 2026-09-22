package com.forum.forumbackend.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.forum.forumbackend.common.context.LoginUser;
import com.forum.forumbackend.common.context.UserContext;
import com.forum.forumbackend.common.exception.BusinessException;
import com.forum.forumbackend.common.util.JwtUtil;
import com.forum.forumbackend.dto.BindEmailRequest;
import com.forum.forumbackend.dto.ChangePasswordRequest;
import com.forum.forumbackend.dto.LoginRequest;
import com.forum.forumbackend.dto.NicknameRequest;
import com.forum.forumbackend.dto.RegisterRequest;
import com.forum.forumbackend.dto.ResetPasswordRequest;
import com.forum.forumbackend.entity.User;
import com.forum.forumbackend.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class UserService {
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final VerifyCodeService verifyCodeService;
    @Value("${forum.upload.dir}")
    private String uploadDir;
    private static final Set<String> ALLOWED_IMAGE_EXT = Set.of("jpg", "jpeg", "png", "gif", "webp");

    @Transactional(rollbackFor = Exception.class)
    public User register(RegisterRequest req) {
        if (userMapper.exists(Wrappers.<User>lambdaQuery().eq(User::getStudentId, req.getStudentId()))) {
            throw new BusinessException(400, "该学号已被注册");
        }
        if (userMapper.exists(Wrappers.<User>lambdaQuery().eq(User::getNickname, req.getNickname()))) {
            throw new BusinessException(400, "该昵称已被占用");
        }
        String email = normalizeEmail(req.getEmail());
        if (emailUsedByNormalUser(email, null)) {
            throw new BusinessException(400, "该邮箱已被注册");
        }
        verifyCodeService.verify(email, VerifyCodeService.SCENE_REGISTER, req.getCode());
        User user = new User();
        user.setStudentId(req.getStudentId());
        user.setNickname(req.getNickname());
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(req.getPassword()));
        user.setRole("USER");
        user.setCreatedAt(LocalDateTime.now());
        userMapper.insert(user);
        return user;
    }
    public Map<String, Object> login(LoginRequest req) {
        User user = userMapper.selectOne(Wrappers.<User>lambdaQuery()
                .eq(User::getStudentId, req.getAccount())
                .or().eq(User::getNickname, req.getAccount()));
        if (user == null || !passwordEncoder.matches(req.getPassword(), user.getPasswordHash())) {
            throw new BusinessException(400, "账号或密码错误");
        }
        String token = jwtUtil.generate(new LoginUser(user.getId(), user.getNickname(), user.getRole()));
        return Map.of("token", token, "user", user);
    }
    public User getUserById(Long id) {
        User user = userMapper.selectById(id);
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }
        return user;
    }
    @Transactional(rollbackFor = Exception.class)
    public User updateNickname(NicknameRequest req) {
        LoginUser current = UserContext.require();
        String nickname = req.getNickname().trim();
        if (nickname.isEmpty()) {
            throw new BusinessException(400, "昵称不能为空");
        }
        if (userMapper.exists(Wrappers.<User>lambdaQuery()
                .eq(User::getNickname, nickname)
                .ne(User::getId, current.getUserId()))) {
            throw new BusinessException(400, "该昵称已被占用");
        }
        User user = userMapper.selectById(current.getUserId());
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }
        user.setNickname(nickname);
        userMapper.updateById(user);
        return user;
    }
    @Transactional(rollbackFor = Exception.class)
    public void changePassword(ChangePasswordRequest req) {
        LoginUser current = UserContext.require();
        User user = userMapper.selectById(current.getUserId());
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }
        if (!passwordEncoder.matches(req.getOldPassword(), user.getPasswordHash())) {
            throw new BusinessException(400, "当前密码不正确");
        }
        if (req.getOldPassword().equals(req.getNewPassword())) {
            throw new BusinessException(400, "新密码不能与当前密码相同");
        }
        user.setPasswordHash(passwordEncoder.encode(req.getNewPassword()));
        userMapper.updateById(user);
    }

    private boolean emailUsedByNormalUser(String email, Long excludeUserId) {
        return userMapper.exists(Wrappers.<User>lambdaQuery()
                .eq(User::getEmail, email)
                .eq(User::getRole, "USER")
                .ne(excludeUserId != null, User::getId, excludeUserId));
    }
    private User findAccount(String account) {
        return userMapper.selectOne(Wrappers.<User>lambdaQuery()
                .eq(User::getStudentId, account)
                .or().eq(User::getNickname, account));
    }
    public void sendRegisterCode(String email) {
        String normalized = normalizeEmail(email);
        if (emailUsedByNormalUser(normalized, null)) {
            throw new BusinessException(400, "该邮箱已被注册");
        }
        verifyCodeService.send(normalized, VerifyCodeService.SCENE_REGISTER);
    }
    public void sendForgotCode(String account, String email) {
        User user = findAccount(account == null ? "" : account.trim());
        String normalized = normalizeEmail(email);
        if (user == null || !normalized.equals(normalizeEmail(user.getEmail()))) {
            throw new BusinessException(400, "账号与绑定邮箱不匹配");
        }
        verifyCodeService.send(normalized, VerifyCodeService.SCENE_RESET);
    }
    @Transactional(rollbackFor = Exception.class)
    public void resetPassword(ResetPasswordRequest req) {
        User user = findAccount(req.getAccount().trim());
        String normalized = normalizeEmail(req.getEmail());
        if (user == null || !normalized.equals(normalizeEmail(user.getEmail()))) {
            throw new BusinessException(400, "账号与绑定邮箱不匹配");
        }
        verifyCodeService.verify(normalized, VerifyCodeService.SCENE_RESET, req.getCode());
        user.setPasswordHash(passwordEncoder.encode(req.getNewPassword()));
        userMapper.updateById(user);
    }
    public void sendBindCode(String email) {
        LoginUser current = UserContext.require();
        String normalized = normalizeEmail(email);
        if (!current.isAdmin() && emailUsedByNormalUser(normalized, current.getUserId())) {
            throw new BusinessException(400, "该邮箱已被其他用户绑定");
        }
        verifyCodeService.send(normalized, VerifyCodeService.SCENE_BIND);
    }
    @Transactional(rollbackFor = Exception.class)
    public User updateEmail(BindEmailRequest req) {
        LoginUser current = UserContext.require();
        String normalized = normalizeEmail(req.getEmail());
        if (!current.isAdmin() && emailUsedByNormalUser(normalized, current.getUserId())) {
            throw new BusinessException(400, "该邮箱已被其他用户绑定");
        }
        verifyCodeService.verify(normalized, VerifyCodeService.SCENE_BIND, req.getCode());
        User user = userMapper.selectById(current.getUserId());
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }
        user.setEmail(normalized);
        userMapper.updateById(user);
        return user;
    }
    private String normalizeEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase();
    }
    @Transactional(rollbackFor = Exception.class)
    public User updateAvatar(MultipartFile file) {
        LoginUser current = UserContext.require();
        if (file == null || file.isEmpty()) {
            throw new BusinessException(400, "请选择图片文件");
        }
        String original = file.getOriginalFilename();
        String ext = "";
        if (original != null && original.lastIndexOf('.') > -1) {
            ext = original.substring(original.lastIndexOf('.') + 1).toLowerCase();
        }
        if (!ALLOWED_IMAGE_EXT.contains(ext)) {
            throw new BusinessException(400, "仅支持 jpg/jpeg/png/gif/webp 格式图片");
        }
        String filename = current.getUserId() + "_" + System.currentTimeMillis() + "." + ext;
        try {
            Path dir = Paths.get(uploadDir).toAbsolutePath().normalize();
            Files.createDirectories(dir);
            file.transferTo(dir.resolve(filename).toFile());
        } catch (IOException e) {
            throw new BusinessException(500, "头像保存失败：" + e.getMessage());
        }
        User user = userMapper.selectById(current.getUserId());
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }
        user.setAvatarUrl("/uploads/" + filename);
        userMapper.updateById(user);
        return user;
    }
}
