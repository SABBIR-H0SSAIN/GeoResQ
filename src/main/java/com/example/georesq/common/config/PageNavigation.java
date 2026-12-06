package com.example.georesq.common.config;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

@ControllerAdvice
class PageNavigation {
    @ModelAttribute("pagePath")
    String pagePath(HttpServletRequest request) {
        return request.getRequestURI().substring(request.getContextPath().length());
    }
}
