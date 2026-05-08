package com.movie.recommendation.controller;

import com.movie.recommendation.entity.Feedback;
import com.movie.recommendation.entity.Notification;
import com.movie.recommendation.entity.User;
import com.movie.recommendation.service.FeedbackService;
import com.movie.recommendation.service.NotificationService;
import com.movie.recommendation.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import jakarta.servlet.http.HttpSession;
import java.util.Date;

@Controller
@RequestMapping("/feedback")
public class FeedbackController {

    @Autowired
    private FeedbackService feedbackService;

    @Autowired
    private NotificationService notificationService;

    @Autowired
    private UserService userService;

    // 跳转到反馈页面
    @GetMapping("/submit")
    public String submitPage(HttpSession session, Model model) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return "redirect:/user/login";
        }
        return "feedback/submit";
    }

    // 提交反馈
    @PostMapping("/submit")
    public String submit(@RequestParam Integer rating, @RequestParam String content, HttpSession session, Model model) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return "redirect:/user/login";
        }

        Feedback feedback = new Feedback();
        feedback.setUserId(user.getUserId());
        feedback.setUsername(user.getUsername());
        feedback.setRating(rating);
        feedback.setContent(content);
        feedback.setStatus("未解决");

        feedbackService.submit(feedback);

        // 发送通知给管理员
        Notification adminNotification = new Notification();
        adminNotification.setUserId(1); // 假设admin用户的id是1
        adminNotification.setType("反馈");
        adminNotification.setContent("用户 " + user.getUsername() + " 提交了新的反馈，评分：" + rating + "星\n反馈内容：" + content);
        adminNotification.setIsRead(false);
        notificationService.send(adminNotification);

        model.addAttribute("success", "反馈成功！");
        return "feedback/submit";
    }

    // 管理员查看反馈列表
    @GetMapping("/list")
    public String list(Model model, HttpSession session) {
        User user = (User) session.getAttribute("user");
        if (user == null || !"admin".equals(user.getUsername())) {
            return "redirect:/";
        }

        model.addAttribute("feedbacks", feedbackService.findAll());
        return "admin/feedback/list";
    }

    // 管理员查看反馈详情
    @GetMapping("/detail/{feedbackId}")
    public String detail(@PathVariable Integer feedbackId, Model model, HttpSession session) {
        User user = (User) session.getAttribute("user");
        if (user == null || !"admin".equals(user.getUsername())) {
            return "redirect:/";
        }

        model.addAttribute("feedback", feedbackService.findById(feedbackId));
        return "admin/feedback/detail";
    }

    // 跳转到回复页面
    @GetMapping("/reply/{notificationId}")
    public String replyPage(@PathVariable Integer notificationId, Model model, HttpSession session) {
        User user = (User) session.getAttribute("user");
        if (user == null || !"admin".equals(user.getUsername())) {
            return "redirect:/";
        }
        
        // 从通知中获取内容，然后提取用户名
        Notification notification = null;
        Integer userId = 1; // 默认值，防止获取失败
        
        try {
            notification = notificationService.findById(notificationId);
            if (notification != null) {
                // 从通知内容中提取用户名
                String content = notification.getContent();
                java.util.regex.Matcher matcher = java.util.regex.Pattern.compile("用户\s+([^\s]+)\s+提交了新的反馈").matcher(content);
                if (matcher.find()) {
                    String username = matcher.group(1);
                    // 根据用户名获取用户ID
                    User feedbackUser = userService.findByUsername(username);
                    if (feedbackUser != null) {
                        userId = feedbackUser.getUserId();
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        
        model.addAttribute("notificationId", notificationId);
        model.addAttribute("userId", userId);
        return "feedback/reply";
    }

    // 管理员回复反馈
    @PostMapping("/reply")
    public String reply(@RequestParam Integer notificationId, @RequestParam String replyContent, @RequestParam Integer userId, HttpSession session) {
        User user = (User) session.getAttribute("user");
        if (user == null || !"admin".equals(user.getUsername())) {
            return "redirect:/";
        }

        // 获取通知信息，然后提取反馈相关信息
        String feedbackTime = "";
        try {
            Notification notification = notificationService.findById(notificationId);
            if (notification != null) {
                // 获取通知的创建时间，作为反馈的时间
                Date createTime = notification.getCreateTime();
                if (createTime != null) {
                    java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("yyyy年MM月dd日 HH:mm:ss");
                    feedbackTime = sdf.format(createTime);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        // 发送通知给用户
        Notification userNotification = new Notification();
        userNotification.setUserId(userId);
        userNotification.setType("反馈回复");
        userNotification.setContent("管理员回复了您的反馈：您在" + feedbackTime + "反馈的这则消息\n回复内容：" + replyContent);
        userNotification.setIsRead(false);
        notificationService.send(userNotification);

        // 将原通知标记为已读
        notificationService.markAsRead(notificationId);

        return "redirect:/user/profile/notification";
    }

    // 用户标记反馈为已解决
    @PostMapping("/resolve/{feedbackId}")
    public String resolve(@PathVariable Integer feedbackId, HttpSession session, Model model) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return "redirect:/user/login";
        }

        feedbackService.updateStatus(feedbackId, "已解决");
        model.addAttribute("success", "感谢您的使用");
        return "feedback/submit";
    }

    // 用户标记反馈为未解决
    @PostMapping("/unresolve/{feedbackId}")
    public String unresolve(@PathVariable Integer feedbackId, HttpSession session, Model model) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return "redirect:/user/login";
        }

        feedbackService.updateStatus(feedbackId, "未解决");

        // 发送通知给管理员
        Notification adminNotification = new Notification();
        adminNotification.setUserId(1); // 假设admin用户的id是1
        adminNotification.setType("反馈未解决");
        adminNotification.setContent("用户 " + user.getUsername() + " 标记反馈为未解决");
        adminNotification.setIsRead(false);
        notificationService.send(adminNotification);

        model.addAttribute("success", "已再次反馈！");
        return "feedback/submit";
    }

    // 查看用户的反馈历史
    @GetMapping("/history")
    public String history(HttpSession session, Model model) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return "redirect:/user/login";
        }

        // 这里可以添加查询用户反馈历史的逻辑
        return "feedback/history";
    }
}
