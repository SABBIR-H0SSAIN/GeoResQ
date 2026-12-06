package com.example.georesq.common.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.SavedRequestAwareAuthenticationSuccessHandler;
import org.springframework.security.web.savedrequest.RequestCache;

import com.example.georesq.user.RoleName;

final class WorkspaceLoginSuccessHandler extends SavedRequestAwareAuthenticationSuccessHandler {
    WorkspaceLoginSuccessHandler(RequestCache requestCache) {
        setRequestCache(requestCache);
    }

    @Override
    protected String determineTargetUrl(HttpServletRequest request, HttpServletResponse response,
            Authentication authentication) {
        if (authentication.getPrincipal() instanceof UserPrincipal user) {
            if (user.hasRole(RoleName.ADMIN)) {
                return "/admin/dashboard";
            }
            if (user.hasRole(RoleName.RESCUE_TEAM)) {
                return "/teams/me";
            }
            if (user.hasRole(RoleName.CITIZEN)) {
                return "/requests";
            }
        }
        return "/account";
    }
}
