package com.spendsmart.auth.security;

import com.spendsmart.auth.entity.User;
import com.spendsmart.auth.repository.UserRepository;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
@RequiredArgsConstructor
@Slf4j
public class OAuth2SuccessHandler implements AuthenticationSuccessHandler {

    private final UserRepository userRepository;
    private final JwtUtil jwtUtil;

    //Converts Google login to JWT login
    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
                                        Authentication authentication) throws IOException, ServletException {
        
        //Gets Google user
        OAuth2User oauthUser = (OAuth2User) authentication.getPrincipal();
        
        //Extract Google Data
        String email = oauthUser.getAttribute("email");
        String name = oauthUser.getAttribute("name");

        //CHECK DATABASE
        User user = userRepository.findByEmail(email).orElse(null);
        if (user == null) {
            user = new User();
            user.setEmail(email);
            user.setName(name);
            user.setRole("USER");
            user.setProvider("GOOGLE");
            user.setPassword("");
            //if user doesn't exist creates account automatically
            userRepository.save(user);
        }

        //GENERATE JWT
        String token = jwtUtil.generateToken(user.getEmail(), user.getRole(), user.getName(), user.getId());
        
        //REDIRECT FRONTEND; Frontend receives JWT
        String frontendUrl = System.getenv("FRONTEND_URL");
        if (frontendUrl == null || frontendUrl.isEmpty()) {
            frontendUrl = "http://localhost:5173";
        }
        response.sendRedirect(frontendUrl + "/oauth-success?token=" + token);
    }
}
