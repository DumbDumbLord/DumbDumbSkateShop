package com.comp5348.store.config.security;

import com.comp5348.store.model.LoginUser;
import com.comp5348.store.model.User;
import com.comp5348.store.repository.UserRepository;
import com.comp5348.store.util.JwtUtil;
import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {
    private final UserRepository users;

    public JwtAuthenticationFilter(UserRepository users) { this.users = users; }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String auth = request.getHeader("Authorization");
        if (auth != null && auth.startsWith("Bearer ") && SecurityContextHolder.getContext().getAuthentication() == null) {
            String token = auth.substring(7);
            try {
                Claims claims = JwtUtil.parseJWT(token);
                String sub = claims.getSubject(); // we store userId as subject
                Long userId = Long.valueOf(sub);
                User user = users.findById(userId).orElse(null);
                if (user != null) {
                    LoginUser principal = new LoginUser(user);
                    UsernamePasswordAuthenticationToken authentication =
                            new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());
                    authentication.setDetails(request);
                    SecurityContextHolder.getContext().setAuthentication(authentication);
                }
            } catch (Exception ignored) {
                // invalid token: ignore and continue without authentication
            }
        }
        filterChain.doFilter(request, response);
    }
}

