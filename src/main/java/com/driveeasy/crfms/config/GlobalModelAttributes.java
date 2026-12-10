package com.driveeasy.crfms.config;

import com.driveeasy.crfms.common.CurrencyUtil;
import com.driveeasy.crfms.notification.NotificationService;
import com.driveeasy.crfms.user.User;
import com.driveeasy.crfms.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.util.Collections;

@ControllerAdvice
@RequiredArgsConstructor
public class GlobalModelAttributes {

    private final UserRepository userRepository;
    private final NotificationService notificationService;

    @ModelAttribute
    public void populateCommonAttributes(Authentication authentication, Model model) {
        model.addAttribute("formatPkr", (java.util.function.Function<Double, String>) amt ->
                CurrencyUtil.formatPkr(amt != null ? amt : 0.0));

        if (authentication != null && authentication.isAuthenticated()
                && !"anonymousUser".equals(authentication.getPrincipal())) {
            String email = authentication.getName();
            User user = userRepository.findByEmail(email).orElse(null);
            model.addAttribute("currentUser", user);
            model.addAttribute("unreadCount", notificationService.getUnreadCount(email));
            model.addAttribute("recentNotifications", notificationService.getRecentForUser(email));
        } else {
            model.addAttribute("unreadCount", 0L);
            model.addAttribute("recentNotifications", Collections.emptyList());
        }
    }
}
