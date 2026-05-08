package com.movie.recommendation.controller;

import com.movie.recommendation.entity.User;
import com.movie.recommendation.entity.Notification;
import com.movie.recommendation.service.UserService;
import com.movie.recommendation.service.NotificationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.PathVariable;

import jakarta.servlet.http.HttpSession;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/user")
public class UserController {

    @Autowired
    private UserService userService;

    @Autowired
    private NotificationService notificationService;

    // 存储登录失败次数和最后登录时间
    private static final Map<String, LoginAttempt> loginAttempts = new HashMap<>();
    // 最大失败次数
    private static final int MAX_ATTEMPTS = 10;
    // 冻结时间（毫秒）
    private static final long LOCK_TIME = 30 * 60 * 1000;

    @GetMapping("/login")
    public String loginPage() {
        return "user/login";
    }

    @PostMapping("/login")
    public String login(@RequestParam String username, @RequestParam String password, HttpSession session, Model model) {
        // 检查用户是否被冻结
        if (isLocked(username)) {
            model.addAttribute("error", "账号已被冻结，请30分钟后再试");
            return "user/login";
        }

        // 先检查用户是否存在
        User existingUser = userService.findByUsername(username);
        if (existingUser == null) {
            model.addAttribute("error", "账户不存在，请先注册");
            return "user/login";
        }

        // 检查密码是否匹配
        User user = userService.login(username, password);
        if (user != null) {
            // 登录成功，重置失败次数
            loginAttempts.remove(username);
            session.setAttribute("user", user);
            // 管理员登录时添加欢迎消息
            if ("admin".equals(username)) {
                session.setAttribute("adminWelcome", true);
            }
            return "redirect:/";
        } else {
            // 登录失败，增加失败次数
            incrementAttempts(username);
            int attempts = loginAttempts.get(username).getAttempts();
            if (attempts >= MAX_ATTEMPTS) {
                model.addAttribute("error", "账号已被冻结，请30分钟后再试");
            } else {
                model.addAttribute("error", "密码错误，还有" + (MAX_ATTEMPTS - attempts) + "次机会");
            }
            return "user/login";
        }
    }

    @GetMapping("/register")
    public String registerPage() {
        return "user/register";
    }

    @PostMapping("/register")
    public String register(User user, Model model) {
        try {
            userService.register(user);
            return "redirect:/user/login";
        } catch (Exception e) {
            model.addAttribute("error", "注册失败，请重试");
            return "user/register";
        }
    }

    @GetMapping("/logout")
    public String logout(HttpSession session) {
        session.invalidate();
        return "redirect:/";
    }
    
    // 清除管理员欢迎消息
    @PostMapping("/clear-admin-welcome")
    public void clearAdminWelcome(HttpSession session) {
        session.removeAttribute("adminWelcome");
    }
    
    // 个人中心页面
    @GetMapping("/profile")
    public String profile(HttpSession session, Model model) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return "redirect:/user/login";
        }
        // 获取用户通知
        try {
            List<Notification> notifications = notificationService.findByUserId(user.getUserId());
            model.addAttribute("notifications", notifications);
            // 获取未读通知数量
            int unreadCount = notificationService.countUnreadByUserId(user.getUserId());
            model.addAttribute("unreadCount", unreadCount);
        } catch (Exception e) {
            // 当notification表不存在时，返回空列表
            model.addAttribute("notifications", new ArrayList<>());
            model.addAttribute("unreadCount", 0);
        }
        return "user/profile";
    }

    // 基础资料页面
    @GetMapping("/profile/basic")
    public String basicProfile(HttpSession session, Model model) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return "redirect:/user/login";
        }
        // 获取未读通知数量
        try {
            int unreadCount = notificationService.countUnreadByUserId(user.getUserId());
            model.addAttribute("unreadCount", unreadCount);
        } catch (Exception e) {
            model.addAttribute("unreadCount", 0);
        }
        return "user/basic";
    }

    // 账号设置页面
    @GetMapping("/profile/account")
    public String accountSettings(HttpSession session, Model model) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return "redirect:/user/login";
        }
        // 获取未读通知数量
        try {
            int unreadCount = notificationService.countUnreadByUserId(user.getUserId());
            model.addAttribute("unreadCount", unreadCount);
        } catch (Exception e) {
            model.addAttribute("unreadCount", 0);
        }
        return "user/account";
    }

    // 偏好设置页面
    @GetMapping("/profile/preference")
    public String preferenceSettings(HttpSession session, Model model) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return "redirect:/user/login";
        }
        // 获取未读通知数量
        try {
            int unreadCount = notificationService.countUnreadByUserId(user.getUserId());
            model.addAttribute("unreadCount", unreadCount);
        } catch (Exception e) {
            model.addAttribute("unreadCount", 0);
        }
        return "user/preference";
    }

    // 历史浏览页面
    @GetMapping("/profile/history")
    public String history(HttpSession session, Model model) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return "redirect:/user/login";
        }
        // 获取未读通知数量
        try {
            int unreadCount = notificationService.countUnreadByUserId(user.getUserId());
            model.addAttribute("unreadCount", unreadCount);
        } catch (Exception e) {
            model.addAttribute("unreadCount", 0);
        }
        return "user/history";
    }

    // 收藏夹页面
    @GetMapping("/profile/favorite")
    public String favorite(HttpSession session, Model model) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return "redirect:/user/login";
        }
        // 获取未读通知数量
        try {
            int unreadCount = notificationService.countUnreadByUserId(user.getUserId());
            model.addAttribute("unreadCount", unreadCount);
        } catch (Exception e) {
            model.addAttribute("unreadCount", 0);
        }
        return "user/favorite";
    }

    // 我的评分页面
    @GetMapping("/profile/rating")
    public String rating(HttpSession session, Model model) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return "redirect:/user/login";
        }
        // 获取未读通知数量
        try {
            int unreadCount = notificationService.countUnreadByUserId(user.getUserId());
            model.addAttribute("unreadCount", unreadCount);
        } catch (Exception e) {
            model.addAttribute("unreadCount", 0);
        }
        return "user/rating";
    }

    // 我的评论页面
    @GetMapping("/profile/comment")
    public String comment(HttpSession session, Model model) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return "redirect:/user/login";
        }
        // 获取未读通知数量
        try {
            int unreadCount = notificationService.countUnreadByUserId(user.getUserId());
            model.addAttribute("unreadCount", unreadCount);
        } catch (Exception e) {
            model.addAttribute("unreadCount", 0);
        }
        return "user/comment";
    }

    // 点赞/收藏页面
    @GetMapping("/profile/like")
    public String like(HttpSession session, Model model) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return "redirect:/user/login";
        }
        // 获取未读通知数量
        try {
            int unreadCount = notificationService.countUnreadByUserId(user.getUserId());
            model.addAttribute("unreadCount", unreadCount);
        } catch (Exception e) {
            model.addAttribute("unreadCount", 0);
        }
        return "user/like";
    }

    // 个性化推荐页面
    @GetMapping("/profile/recommendation")
    public String recommendation(HttpSession session, Model model) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return "redirect:/user/login";
        }
        // 获取未读通知数量
        try {
            int unreadCount = notificationService.countUnreadByUserId(user.getUserId());
            model.addAttribute("unreadCount", unreadCount);
        } catch (Exception e) {
            model.addAttribute("unreadCount", 0);
        }
        return "user/recommendation";
    }

    // 不感兴趣设置页面
    @GetMapping("/profile/block")
    public String block(HttpSession session, Model model) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return "redirect:/user/login";
        }
        // 获取未读通知数量
        try {
            int unreadCount = notificationService.countUnreadByUserId(user.getUserId());
            model.addAttribute("unreadCount", unreadCount);
        } catch (Exception e) {
            model.addAttribute("unreadCount", 0);
        }
        return "user/block";
    }

    // 偏好重置页面
    @GetMapping("/profile/reset")
    public String reset(HttpSession session, Model model) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return "redirect:/user/login";
        }
        // 获取未读通知数量
        try {
            int unreadCount = notificationService.countUnreadByUserId(user.getUserId());
            model.addAttribute("unreadCount", unreadCount);
        } catch (Exception e) {
            model.addAttribute("unreadCount", 0);
        }
        return "user/reset";
    }

    // 消息通知页面
    @GetMapping("/profile/notification")
    public String notification(HttpSession session, Model model) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return "redirect:/user/login";
        }
        // 获取用户通知
        try {
            List<Notification> notifications = notificationService.findByUserId(user.getUserId());
            model.addAttribute("notifications", notifications);
            // 获取未读通知数量
            int unreadCount = notificationService.countUnreadByUserId(user.getUserId());
            model.addAttribute("unreadCount", unreadCount);
        } catch (Exception e) {
            // 当notification表不存在时，返回空列表
            model.addAttribute("notifications", new ArrayList<>());
            model.addAttribute("unreadCount", 0);
        }
        return "user/notification";
    }

    // 邮箱注册页面
    @GetMapping("/email/register")
    public String emailRegisterPage() {
        return "user/email-register";
    }

    // 邮箱注册
    @PostMapping("/email/register")
    public String emailRegister(@RequestParam String email, @RequestParam String password, Model model) {
        try {
            // 这里可以添加邮箱注册逻辑
            return "redirect:/user/login";
        } catch (Exception e) {
            model.addAttribute("error", "注册失败，请重试");
            return "user/email-register";
        }
    }

    // 邮箱登录
    @PostMapping("/email/login")
    public String emailLogin(@RequestParam String username, @RequestParam String password, HttpSession session, Model model) {
        // 检查用户是否被冻结
        if (isLocked(username)) {
            model.addAttribute("error", "账号已被冻结，请30分钟后再试");
            return "user/login";
        }

        // 这里可以添加邮箱登录逻辑
        User user = userService.login(username, password);
        if (user != null) {
            // 登录成功，重置失败次数
            loginAttempts.remove(username);
            session.setAttribute("user", user);
            return "redirect:/";
        } else {
            // 登录失败，增加失败次数
            incrementAttempts(username);
            int attempts = loginAttempts.get(username).getAttempts();
            if (attempts >= MAX_ATTEMPTS) {
                model.addAttribute("error", "账号已被冻结，请30分钟后再试");
            } else {
                model.addAttribute("error", "邮箱或密码错误，还有" + (MAX_ATTEMPTS - attempts) + "次机会");
            }
            return "user/login";
        }
    }



    // 检查用户是否被冻结
    private boolean isLocked(String username) {
        if (!loginAttempts.containsKey(username)) {
            return false;
        }
        LoginAttempt attempt = loginAttempts.get(username);
        if (attempt.getAttempts() < MAX_ATTEMPTS) {
            return false;
        }
        long lockTime = attempt.getLastAttemptTime() + LOCK_TIME;
        return System.currentTimeMillis() < lockTime;
    }

    // 增加失败次数
    private void incrementAttempts(String username) {
        if (!loginAttempts.containsKey(username)) {
            loginAttempts.put(username, new LoginAttempt(1, System.currentTimeMillis()));
        } else {
            LoginAttempt attempt = loginAttempts.get(username);
            attempt.setAttempts(attempt.getAttempts() + 1);
            attempt.setLastAttemptTime(System.currentTimeMillis());
        }
    }

    // 登录尝试类
    private static class LoginAttempt {
        private int attempts;
        private long lastAttemptTime;

        public LoginAttempt(int attempts, long lastAttemptTime) {
            this.attempts = attempts;
            this.lastAttemptTime = lastAttemptTime;
        }

        public int getAttempts() {
            return attempts;
        }

        public void setAttempts(int attempts) {
            this.attempts = attempts;
        }

        public long getLastAttemptTime() {
            return lastAttemptTime;
        }

        public void setLastAttemptTime(long lastAttemptTime) {
            this.lastAttemptTime = lastAttemptTime;
        }
    }

    // 标记通知为已读
    @PostMapping("/notification/read/{notificationId}")
    @ResponseBody
    public Map<String, Object> markNotificationAsRead(@PathVariable Integer notificationId) {
        Map<String, Object> result = new HashMap<>();
        try {
            System.out.println("标记通知为已读，ID: " + notificationId);
            notificationService.markAsRead(notificationId);
            result.put("success", true);
            System.out.println("标记成功");
        } catch (Exception e) {
            e.printStackTrace();
            result.put("success", false);
            result.put("error", e.getMessage());
            System.out.println("标记失败: " + e.getMessage());
        }
        return result;
    }
    
    // 根据用户名获取用户ID
    @GetMapping("/id-by-username")
    @ResponseBody
    public Map<String, Object> getUserIdByUsername(@RequestParam String username) {
        Map<String, Object> result = new HashMap<>();
        try {
            User user = userService.findByUsername(username);
            if (user != null) {
                result.put("success", true);
                result.put("userId", user.getUserId());
            } else {
                result.put("success", false);
                result.put("error", "用户不存在");
            }
        } catch (Exception e) {
            e.printStackTrace();
            result.put("success", false);
            result.put("error", e.getMessage());
        }
        return result;
    }
    
    // 标记所有通知为已读
    @PostMapping("/notification/read-all")
    @ResponseBody
    public Map<String, Object> markAllNotificationsAsRead(HttpSession session) {
        Map<String, Object> result = new HashMap<>();
        try {
            User user = (User) session.getAttribute("user");
            if (user == null) {
                result.put("success", false);
                result.put("error", "用户未登录");
                return result;
            }
            notificationService.markAllAsRead(user.getUserId());
            result.put("success", true);
        } catch (Exception e) {
            e.printStackTrace();
            result.put("success", false);
            result.put("error", e.getMessage());
        }
        return result;
    }
    
    // 批量标记通知为已读
    @PostMapping("/notification/read-selected")
    @ResponseBody
    public Map<String, Object> markSelectedNotificationsAsRead(@RequestBody Map<String, List<Integer>> request, HttpSession session) {
        Map<String, Object> result = new HashMap<>();
        try {
            User user = (User) session.getAttribute("user");
            if (user == null) {
                result.put("success", false);
                result.put("error", "用户未登录");
                return result;
            }
            List<Integer> notificationIds = request.get("notificationIds");
            if (notificationIds == null || notificationIds.isEmpty()) {
                result.put("success", false);
                result.put("error", "请选择要标记为已读的通知");
                return result;
            }
            notificationService.markSelectedAsRead(notificationIds, user.getUserId());
            result.put("success", true);
        } catch (Exception e) {
            e.printStackTrace();
            result.put("success", false);
            result.put("error", e.getMessage());
        }
        return result;
    }
    
    // 批量删除通知
    @PostMapping("/notification/delete-selected")
    @ResponseBody
    public Map<String, Object> deleteSelectedNotifications(@RequestBody Map<String, List<Integer>> request, HttpSession session) {
        Map<String, Object> result = new HashMap<>();
        try {
            User user = (User) session.getAttribute("user");
            if (user == null) {
                result.put("success", false);
                result.put("error", "用户未登录");
                return result;
            }
            List<Integer> notificationIds = request.get("notificationIds");
            if (notificationIds == null || notificationIds.isEmpty()) {
                result.put("success", false);
                result.put("error", "请选择要删除的通知");
                return result;
            }
            notificationService.deleteSelected(notificationIds, user.getUserId());
            result.put("success", true);
        } catch (Exception e) {
            e.printStackTrace();
            result.put("success", false);
            result.put("error", e.getMessage());
        }
        return result;
    }
    
    // 删除所有通知
    @PostMapping("/notification/delete-all")
    @ResponseBody
    public Map<String, Object> deleteAllNotifications(HttpSession session) {
        Map<String, Object> result = new HashMap<>();
        try {
            User user = (User) session.getAttribute("user");
            if (user == null) {
                result.put("success", false);
                result.put("error", "用户未登录");
                return result;
            }
            notificationService.deleteAll(user.getUserId());
            result.put("success", true);
        } catch (Exception e) {
            e.printStackTrace();
            result.put("success", false);
            result.put("error", e.getMessage());
        }
        return result;
    }
}
