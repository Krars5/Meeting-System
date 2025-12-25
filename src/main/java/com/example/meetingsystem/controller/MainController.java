package com.example.meetingsystem.controller;

import com.example.meetingsystem.model.*;
import com.example.meetingsystem.repo.*;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;

@Controller
public class MainController {

    @Autowired private UserRepository userRepo;
    @Autowired private MeetingRoomRepository roomRepo;
    @Autowired private BookingRepository bookingRepo;

    // --- 登录相关 ---
    @GetMapping("/")
    public String index() { return "login"; }

    @GetMapping("/login")
    public String toLoginPage() {
        return "login"; // 这里对应你的 login.html 文件名
    }

    @PostMapping("/login")
    public String login(@RequestParam String username, @RequestParam String password, HttpSession session, Model model) {
        User user = userRepo.findByUsername(username);
        if (user != null && user.getPassword().equals(password)) {
            session.setAttribute("user", user);
            return user.getRole().equals("ADMIN") ? "redirect:/admin" : "redirect:/user";
        }
        model.addAttribute("error", "用户名或密码错误");
        return "login";
    }

    @GetMapping("/logout")
    public String logout(HttpSession session) {
        session.invalidate();
        return "redirect:/";
    }

    //注册功能
    @GetMapping("/register")
    public String toRegister() {
        return "register"; // 这里对应你的 register.html 文件名
    }

    @PostMapping("/register")
    public String register(User user, Model model) {
        // 简单的查重逻辑：看看用户名是不是被人用了
        User existUser = userRepo.findByUsername(user.getUsername());
        if (existUser != null) {
            model.addAttribute("error", "用户名已存在！");
            return "register"; // 失败，回退到注册页并报错
        }

        // 设置默认角色为普通用户 (非常重要！防止注册成管理员)
        user.setRole("USER");

        // 保存到数据库
        userRepo.save(user);

        // 注册成功，去登录页，并带个提示
        return "redirect:/login";
    }

    // --- 管理员功能 (ADMIN) ---
    @GetMapping("/admin")
    public String adminDashboard(HttpSession session, Model model) {
        User user = (User) session.getAttribute("user");
        if (user == null || !"ADMIN".equals(user.getRole())) return "redirect:/";

        model.addAttribute("rooms", roomRepo.findAll());
        // 管理员可以看所有预定，但UI上不给修改入口
        model.addAttribute("allBookings", bookingRepo.findAll());
        return "admin_dashboard";
    }

    @PostMapping("/admin/addRoom")
    public String addRoom(MeetingRoom room, HttpSession session) {
        User user = (User) session.getAttribute("user");
        if (user != null && "ADMIN".equals(user.getRole())) {
            roomRepo.save(room);
        }
        return "redirect:/admin";
    }

    @GetMapping("/admin/deleteRoom/{id}")
    public String deleteRoom(@PathVariable Long id, HttpSession session) {
        User user = (User) session.getAttribute("user");
        if (user != null && "ADMIN".equals(user.getRole())) {
            roomRepo.deleteById(id);
        }
        return "redirect:/admin";
    }

    // --- 普通用户功能 (USER) ---
    @GetMapping("/user")
    public String userDashboard(HttpSession session, Model model) {
        User user = (User) session.getAttribute("user");
        if (user == null || !"USER".equals(user.getRole())) return "redirect:/";

        model.addAttribute("rooms", roomRepo.findAll());
        model.addAttribute("myBookings", bookingRepo.findByUserId(user.getId()));
        return "user_dashboard";
    }

    @PostMapping("/user/book")
    public String bookRoom(@RequestParam Long roomId, @RequestParam String start, @RequestParam String end, HttpSession session) {
        User user = (User) session.getAttribute("user");

        // 1. 先校验登录状态
        if (user == null || !"USER".equals(user.getRole())) {
            return "redirect:/login";
        }

        try {
            // 2. 先解析时间 (放到最前面)
            LocalDateTime startTime = LocalDateTime.parse(start);
            LocalDateTime endTime = LocalDateTime.parse(end);
            LocalDateTime now = LocalDateTime.now();

            // 3. 开始执行规则校验 (拦截不合法的数据)

            // 规则一：不能预定过去的时间
            if (startTime.isBefore(now)) {
                return "redirect:/user?error=pastTime";
            }

            // 规则二：必须提前30分钟预定 (截止预定)
            if (startTime.isBefore(now.plusMinutes(30))) {
                return "redirect:/user?error=tooLateToBook";
            }

            // 规则三：结束时间必须在开始时间之后
            if (endTime.isBefore(startTime)) {
                return "redirect:/user?error=timeError";
            }
            // 规则四：检查时间冲突
            int conflictCount = bookingRepo.countOverlappingBookings(roomId, startTime, endTime);
            if (conflictCount > 0) {
                return "redirect:/user?error=overlap"; // 冲突了，报错
            }
            // 规则五：单次会议不能超过6小时 (防止长时间占用)
            if (java.time.Duration.between(startTime, endTime).toHours() > 6) {
                return "redirect:/user?error=tooLong";
            }
            Booking booking = new Booking();
            booking.setUserId(user.getId());
            booking.setUsername(user.getUsername());
            // 注意：这里最好判断一下 room 是否存在，防止空指针
            booking.setRoom(roomRepo.findById(roomId).orElse(null));
            booking.setStartTime(startTime);
            booking.setEndTime(endTime);


            bookingRepo.save(booking);

        } catch (Exception e) {
            // 防止时间格式解析错误导致系统崩溃
            return "redirect:/user?error=systemError";
        }

        return "redirect:/user";
    }

    @GetMapping("/user/cancelBooking/{id}")
    public String cancelBooking(@PathVariable Long id, HttpSession session) {
        User user = (User) session.getAttribute("user");
        if (user != null) {
            // 1. 先找到这个预定
            Booking booking = bookingRepo.findById(id).orElse(null);

            // 2. 确认预定存在，且是当前用户本人的
            if (booking != null && booking.getUserId().equals(user.getId())) {
                // 如果 (现在时间 + 1小时) 已经超过了 会议开始时间，说明只剩不到1小时了，拦截！
                if (LocalDateTime.now().plusHours(1).isAfter(booking.getStartTime())) {
                    return "redirect:/user?error=cancelTooLate"; // 直接返回错误，不执行删除
                }

                bookingRepo.delete(booking);
            }
        }
        return "redirect:/user";
    }
}