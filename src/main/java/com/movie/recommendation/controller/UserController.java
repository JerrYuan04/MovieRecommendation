package com.movie.recommendation.controller;

import com.movie.recommendation.entity.Collect;
import com.movie.recommendation.entity.Comment;
import com.movie.recommendation.entity.Movie;
import com.movie.recommendation.entity.NotInterested;
import com.movie.recommendation.entity.Rating;
import com.movie.recommendation.entity.User;
import com.movie.recommendation.entity.Notification;
import com.movie.recommendation.entity.WatchHistory;
import com.movie.recommendation.service.CommentService;
import com.movie.recommendation.service.CollectService;
import com.movie.recommendation.service.MovieService;
import com.movie.recommendation.service.UserService;
import com.movie.recommendation.service.NotificationService;
import com.movie.recommendation.service.NotInterestedService;
import com.movie.recommendation.service.RatingService;
import com.movie.recommendation.service.RecommendationService;
import com.movie.recommendation.service.WatchHistoryService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.multipart.MultipartFile;

import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.time.Year;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/user")
public class UserController {

    private static final String MAINLAND_PHONE_REGEX = "^1[3-9]\\d{9}$";
    private static final String EMAIL_REGEX = "^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$";

    @Autowired
    private UserService userService;

    @Autowired
    private NotificationService notificationService;

    @Autowired
    private CollectService collectService;

    @Autowired
    private MovieService movieService;

    @Autowired
    private RecommendationService recommendationService;

    @Autowired
    private NotInterestedService notInterestedService;

    @Autowired
    private RatingService ratingService;

    @Autowired
    private CommentService commentService;

    @Autowired
    private WatchHistoryService watchHistoryService;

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
        User existingUser = userService.findByLoginIdentifier(username);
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
    public String register(User user, @RequestParam(required = false) String confirmPassword, Model model) {
        try {
            String passwordError = validatePassword(user.getPassword());
            if (passwordError != null) {
                model.addAttribute("error", passwordError);
                return "user/register";
            }
            if (confirmPassword != null && !user.getPassword().equals(confirmPassword)) {
                model.addAttribute("error", "两次输入的密码不一致");
                return "user/register";
            }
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
    @ResponseBody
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
        User refreshedUser = userService.findById(user.getUserId());
        if (refreshedUser != null) {
            session.setAttribute("user", refreshedUser);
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

    @PostMapping("/profile/basic")
    public String updateBasicProfile(@RequestParam(required = false) String phone,
                                     @RequestParam(required = false) String email,
                                     @RequestParam(required = false) MultipartFile avatar,
                                     HttpSession session,
                                     Model model) {
        User sessionUser = (User) session.getAttribute("user");
        if (sessionUser == null) {
            return "redirect:/user/login";
        }

        User currentUser = userService.findById(sessionUser.getUserId());
        if (currentUser == null) {
            session.invalidate();
            return "redirect:/user/login";
        }

        String normalizedPhone = normalizeBlank(phone);
        String normalizedEmail = normalizeBlank(email);
        model.addAttribute("phoneValue", phone == null ? "" : phone.trim());
        model.addAttribute("emailValue", email == null ? "" : email.trim());

        try {
            String phoneError = validateMainlandPhone(normalizedPhone);
            if (phoneError != null) {
                model.addAttribute("error", phoneError);
                addUnreadCount(model, currentUser.getUserId());
                return "user/basic";
            }

            String emailError = validateEmail(normalizedEmail);
            if (emailError != null) {
                model.addAttribute("error", emailError);
                addUnreadCount(model, currentUser.getUserId());
                return "user/basic";
            }

            if (isIdentifierUsedByAnotherUser(normalizedPhone, currentUser.getUserId())) {
                model.addAttribute("error", "该手机号已绑定其他账号");
                addUnreadCount(model, currentUser.getUserId());
                return "user/basic";
            }
            if (isIdentifierUsedByAnotherUser(normalizedEmail, currentUser.getUserId())) {
                model.addAttribute("error", "该邮箱已绑定其他账号");
                addUnreadCount(model, currentUser.getUserId());
                return "user/basic";
            }

            currentUser.setPhone(normalizedPhone);
            currentUser.setEmail(normalizedEmail);
            if (avatar != null && !avatar.isEmpty()) {
                currentUser.setAvatar(toDataUrl(avatar));
            }
            userService.updateBasicProfile(currentUser);
            User refreshedUser = userService.findById(currentUser.getUserId());
            session.setAttribute("user", refreshedUser);
            model.addAttribute("phoneValue", refreshedUser.getPhone());
            model.addAttribute("emailValue", refreshedUser.getEmail());
            model.addAttribute("success", "修改成功");
        } catch (IOException e) {
            model.addAttribute("error", "头像保存失败，请重新选择图片");
        }

        try {
            model.addAttribute("unreadCount", notificationService.countUnreadByUserId(sessionUser.getUserId()));
        } catch (Exception e) {
            model.addAttribute("unreadCount", 0);
        }
        return "user/basic";
    }

    private boolean isIdentifierUsedByAnotherUser(String identifier, Integer userId) {
        String value = normalizeBlank(identifier);
        if (value == null) {
            return false;
        }
        User existingUser = userService.findByLoginIdentifier(value);
        return existingUser != null && !existingUser.getUserId().equals(userId);
    }

    private String validateMainlandPhone(String phone) {
        if (phone == null) {
            return null;
        }
        if (!phone.matches(MAINLAND_PHONE_REGEX)) {
            return "手机号格式不正确，请输入中国大陆11位手机号";
        }
        return null;
    }

    private String validateEmail(String email) {
        if (email == null) {
            return null;
        }
        if (!email.matches(EMAIL_REGEX)) {
            return "邮箱格式不正确，请输入有效邮箱地址";
        }
        return null;
    }

    private String normalizeBlank(String value) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        return value.trim();
    }

    private String toDataUrl(MultipartFile file) throws IOException {
        String contentType = file.getContentType();
        if (contentType == null || !contentType.startsWith("image/")) {
            contentType = "image/png";
        }
        return "data:" + contentType + ";base64," + Base64.getEncoder().encodeToString(file.getBytes());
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
    @PostMapping({"/profile/account", "/profile/account/password"})
    public String updateAccountPassword(@RequestParam String oldPassword,
                                        @RequestParam String newPassword,
                                        @RequestParam String confirmPassword,
                                        HttpSession session,
                                        Model model) {
        User sessionUser = (User) session.getAttribute("user");
        if (sessionUser == null) {
            return "redirect:/user/login";
        }

        User currentUser = userService.findById(sessionUser.getUserId());
        if (currentUser == null) {
            session.invalidate();
            return "redirect:/user/login";
        }

        if (oldPassword == null || !oldPassword.equals(currentUser.getPassword())) {
            model.addAttribute("passwordError", "当前密码错误");
            addUnreadCount(model, currentUser.getUserId());
            return "user/account";
        }
        String passwordError = validatePassword(newPassword);
        if (passwordError != null) {
            model.addAttribute("passwordError", passwordError);
            addUnreadCount(model, currentUser.getUserId());
            return "user/account";
        }
        String confirmPasswordError = validatePassword(confirmPassword);
        if (confirmPasswordError != null) {
            model.addAttribute("passwordError", "确认密码" + confirmPasswordError.substring(2));
            addUnreadCount(model, currentUser.getUserId());
            return "user/account";
        }
        if (newPassword.equals(currentUser.getPassword())) {
            model.addAttribute("passwordError", "新密码不能和当前密码相同");
            addUnreadCount(model, currentUser.getUserId());
            return "user/account";
        }
        if (!newPassword.equals(confirmPassword)) {
            model.addAttribute("passwordError", "两次输入的密码不一致");
            addUnreadCount(model, currentUser.getUserId());
            return "user/account";
        }

        userService.updatePassword(currentUser.getUserId(), newPassword);
        User refreshedUser = userService.findById(currentUser.getUserId());
        session.setAttribute("user", refreshedUser);
        model.addAttribute("passwordSuccess", "密码修改成功");
        addUnreadCount(model, currentUser.getUserId());
        return "user/account";
    }

    @PostMapping("/profile/account/delete")
    @Transactional
    public String deleteAccount(HttpSession session) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return "redirect:/user/login";
        }
        userService.delete(user.getUserId());
        session.invalidate();
        return "redirect:/";
    }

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
        User refreshedUser = userService.findById(user.getUserId());
        if (refreshedUser != null) {
            session.setAttribute("user", refreshedUser);
            user = refreshedUser;
        }
        addPreferenceModel(model, user);
        return "user/preference";
    }

    @PostMapping("/profile/preference")
    public String updatePreferenceSettings(@RequestParam(required = false) String genres,
                                           @RequestParam(required = false) String startYear,
                                           @RequestParam(required = false) String endYear,
                                           HttpSession session,
                                           Model model) {
        User sessionUser = (User) session.getAttribute("user");
        if (sessionUser == null) {
            return "redirect:/user/login";
        }

        List<String> selectedGenres = parseCsv(genres);
        List<String> movieTypes = movieService.findAllTypes();
        Integer parsedStartYear = parseYear(startYear);
        Integer parsedEndYear = parseYear(endYear);
        int currentYear = Year.now().getValue();

        try {
            if ((hasText(startYear) && parsedStartYear == null) || (hasText(endYear) && parsedEndYear == null)) {
                throw new IllegalArgumentException("年代必须填写有效年份");
            }
            if (selectedGenres.size() > 5) {
                throw new IllegalArgumentException("影片兴趣标签最多选择5种类型");
            }
            if (!movieTypes.containsAll(selectedGenres)) {
                throw new IllegalArgumentException("影片兴趣标签只能选择首页上边栏中已有的电影类型");
            }
            if (parsedStartYear != null && (parsedStartYear < 1900 || parsedStartYear > currentYear)) {
                throw new IllegalArgumentException("起始年份必须在1900到" + currentYear + "之间");
            }
            if (parsedEndYear != null && (parsedEndYear < 1900 || parsedEndYear > currentYear)) {
                throw new IllegalArgumentException("结束年份必须在1900到" + currentYear + "之间");
            }
            if (parsedStartYear != null && parsedEndYear != null && parsedStartYear > parsedEndYear) {
                throw new IllegalArgumentException("起始年份不能比结束年份更靠近现在");
            }

            User currentUser = userService.findById(sessionUser.getUserId());
            currentUser.setPreferredGenres(String.join(",", selectedGenres));
            currentUser.setStartYear(parsedStartYear);
            currentUser.setEndYear(parsedEndYear);
            currentUser.setPreferredRegions(null);
            userService.updatePreferences(currentUser);

            User refreshedUser = userService.findById(currentUser.getUserId());
            session.setAttribute("user", refreshedUser);
            model.addAttribute("success", "偏好设置保存成功");
            addPreferenceModel(model, refreshedUser);
        } catch (IllegalArgumentException e) {
            User formUser = userService.findById(sessionUser.getUserId());
            formUser.setPreferredGenres(String.join(",", selectedGenres));
            formUser.setStartYear(parsedStartYear);
            formUser.setEndYear(parsedEndYear);
            formUser.setPreferredRegions(null);
            model.addAttribute("error", e.getMessage());
            addPreferenceModel(model, formUser);
        }

        try {
            model.addAttribute("unreadCount", notificationService.countUnreadByUserId(sessionUser.getUserId()));
        } catch (Exception e) {
            model.addAttribute("unreadCount", 0);
        }
        return "user/preference";
    }

    private void addPreferenceModel(Model model, User user) {
        model.addAttribute("preferenceUser", user);
        model.addAttribute("movieTypes", movieService.findAllTypes());
        model.addAttribute("selectedGenres", parseCsv(user == null ? null : user.getPreferredGenres()));
        model.addAttribute("currentYear", Year.now().getValue());
    }

    private List<String> parseCsv(String value) {
        if (value == null || value.trim().isEmpty()) {
            return Collections.emptyList();
        }
        Set<String> items = new LinkedHashSet<>();
        for (String item : value.split(",")) {
            String normalized = item.trim();
            if (!normalized.isEmpty()) {
                items.add(normalized);
            }
        }
        return new ArrayList<>(items);
    }

    private Integer parseYear(String value) {
        if (!hasText(value)) {
            return null;
        }
        try {
            return Integer.valueOf(value.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private boolean hasText(String value) {
        return value != null && !value.trim().isEmpty();
    }

    private String validatePassword(String password) {
        if (password == null || password.length() < 8 || password.length() > 20) {
            return "密码长度必须在8-20个字符之间";
        }
        if (!password.matches(".*[a-zA-Z].*") || !password.matches(".*[0-9].*")) {
            return "密码必须包含英文和数字";
        }
        return null;
    }

    private void addUnreadCount(Model model, Integer userId) {
        try {
            model.addAttribute("unreadCount", notificationService.countUnreadByUserId(userId));
        } catch (Exception e) {
            model.addAttribute("unreadCount", 0);
        }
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
        model.addAttribute("historyRecords", buildHistoryRecords(user.getUserId()));
        return "user/history";
    }

    @PostMapping("/profile/history/clear")
    public String clearHistory(HttpSession session) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return "redirect:/user/login";
        }
        watchHistoryService.deleteByUserId(user.getUserId());
        return "redirect:/user/profile/history";
    }

    @PostMapping("/profile/history/delete")
    public String deleteHistory(@RequestParam Integer historyId, HttpSession session) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return "redirect:/user/login";
        }
        watchHistoryService.deleteByIdAndUserId(historyId, user.getUserId());
        return "redirect:/user/profile/history";
    }

    // 收藏夹页面
    @GetMapping("/profile/favorite")
    public String favorite(@RequestParam(required = false) String type, HttpSession session, Model model) {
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
        List<Integer> movieIds = collectService.findByUserId(user.getUserId()).stream()
                .map(Collect::getMovieId)
                .collect(Collectors.toList());
        List<Movie> favoriteMovies = movieIds.isEmpty() ? new ArrayList<>() : movieService.findByIds(movieIds);
        if (type != null && !type.trim().isEmpty()) {
            favoriteMovies = favoriteMovies.stream()
                    .filter(movie -> type.equals(movie.getType()))
                    .collect(Collectors.toList());
        }
        model.addAttribute("favoriteMovies", favoriteMovies);
        model.addAttribute("movieTypes", movieService.findAllTypes());
        model.addAttribute("activeType", type);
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
        model.addAttribute("ratingRecords", buildRatingRecords(user.getUserId()));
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
        model.addAttribute("commentRecords", buildCommentRecords(user.getUserId()));
        return "user/comment";
    }

    private List<RatingRecord> buildRatingRecords(Integer userId) {
        return ratingService.findByUserId(userId).stream()
                .map(rating -> new RatingRecord(rating, movieService.findById(rating.getMovieId())))
                .collect(Collectors.toList());
    }

    private List<CommentRecord> buildCommentRecords(Integer userId) {
        return commentService.getCommentsByUserId(userId).stream()
                .map(comment -> new CommentRecord(comment, movieService.findById(comment.getMovieId())))
                .collect(Collectors.toList());
    }

    private List<HistoryRecord> buildHistoryRecords(Integer userId) {
        return watchHistoryService.findByUserId(userId).stream()
                .map(history -> new HistoryRecord(history, movieService.findById(history.getMovieId())))
                .filter(record -> record.getMovie() != null)
                .collect(Collectors.toList());
    }

    // 旧入口保留跳转，个人中心不再展示该页面
    @GetMapping("/profile/like")
    public String like(HttpSession session, Model model) {
        return "redirect:/user/profile/favorite";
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
        model.addAttribute("recommendedMovies", recommendationService.getRecommendedMovies(user.getUserId()));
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
        List<Integer> movieIds = notInterestedService.findByUserId(user.getUserId()).stream()
                .map(NotInterested::getMovieId)
                .collect(Collectors.toList());
        List<Movie> blockedMovies = movieIds.isEmpty() ? new ArrayList<>() : movieService.findByIds(movieIds);
        model.addAttribute("blockedMovies", blockedMovies);
        return "user/block";
    }

    @PostMapping("/profile/block/interested")
    public String moveBlockedMovieToFavorite(@RequestParam Integer movieId, HttpSession session) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return "redirect:/user/login";
        }
        collectService.collectMovie(user.getUserId(), movieId);
        notInterestedService.removeNotInterested(user.getUserId(), movieId);
        return "redirect:/user/profile/block";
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

    @PostMapping("/profile/reset")
    @Transactional
    public String resetViewingInterest(HttpSession session) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return "redirect:/user/login";
        }
        Integer userId = user.getUserId();
        collectService.clearByUserId(userId);
        notInterestedService.clearByUserId(userId);
        recommendationService.getRecommendedMovies(userId);
        return "redirect:/user/profile/recommendation";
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

    public static class RatingRecord {
        private final Rating rating;
        private final Movie movie;

        public RatingRecord(Rating rating, Movie movie) {
            this.rating = rating;
            this.movie = movie;
        }

        public Rating getRating() {
            return rating;
        }

        public Movie getMovie() {
            return movie;
        }
    }

    public static class CommentRecord {
        private final Comment comment;
        private final Movie movie;

        public CommentRecord(Comment comment, Movie movie) {
            this.comment = comment;
            this.movie = movie;
        }

        public Comment getComment() {
            return comment;
        }

        public Movie getMovie() {
            return movie;
        }
    }

    public static class HistoryRecord {
        private final WatchHistory history;
        private final Movie movie;

        public HistoryRecord(WatchHistory history, Movie movie) {
            this.history = history;
            this.movie = movie;
        }

        public WatchHistory getHistory() {
            return history;
        }

        public Movie getMovie() {
            return movie;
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
    @PostMapping(value = "/notification/read/{notificationId}", produces = MediaType.APPLICATION_JSON_VALUE)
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
    
    // Dropdown red dot unread count
    @GetMapping(value = "/notification/unread/count", produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseBody
    public Map<String, Object> getUnreadNotificationCount(HttpSession session) {
        Map<String, Object> result = new HashMap<>();
        User user = (User) session.getAttribute("user");
        if (user == null) {
            result.put("count", 0);
            return result;
        }

        try {
            result.put("count", notificationService.countUnreadByUserId(user.getUserId()));
        } catch (Exception e) {
            result.put("count", 0);
        }
        return result;
    }

    // 根据用户名获取用户ID
    @GetMapping(value = "/id-by-username", produces = MediaType.APPLICATION_JSON_VALUE)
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
    @PostMapping(value = "/notification/read-all", produces = MediaType.APPLICATION_JSON_VALUE)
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
    @PostMapping(value = "/notification/read-selected", produces = MediaType.APPLICATION_JSON_VALUE)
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
    @PostMapping(value = "/notification/delete-selected", produces = MediaType.APPLICATION_JSON_VALUE)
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
    @PostMapping(value = "/notification/delete-all", produces = MediaType.APPLICATION_JSON_VALUE)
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
