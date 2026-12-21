package com.bappul.bappul.config;

import com.bappul.bappul.user.CustomUserDetails;
import com.bappul.bappul.user.CustomUserDetailsService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Slf4j
@Component
@RequiredArgsConstructor
public class JwtStompAuthenticator {

    private final JwtProvider jwtProvider;
    private final CustomUserDetailsService customUserDetailsService;

    public Authentication getAuthentication(String authorizationHeader) {
        try {
            if (!StringUtils.hasText(authorizationHeader) || !authorizationHeader.startsWith("Bearer ")) {
                log.error("STOMP AUTH FAILURE: Missing or malformed Authorization header.");
                return null; // ❗ throw 금지
            }

            String token = authorizationHeader.substring(7);

            if (jwtProvider.validateToken(token)) {

                String uid = jwtProvider.getUidFromToken(token);
                String provider = jwtProvider.getProviderFromToken(token);

                CustomUserDetails userDetails =
                        (CustomUserDetails) customUserDetailsService.loadUserByUidAndProvider(uid, provider);

                log.info("Successfully authenticated user: {}", uid);

                return new UsernamePasswordAuthenticationToken(
                        userDetails, null, userDetails.getAuthorities());
            }

            log.error("STOMP AUTH FAILURE: JWT validation failed.");
            return null; // ❗ throw 금지

        } catch (Exception e) {
            log.error("STOMP AUTH FAILURE (exception): {}", e.getMessage());
            return null; // ❗ throw 금지
        }
    }
}