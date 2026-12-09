package com.campusfix.security;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import com.campusfix.entity.Role;
import jakarta.servlet.ServletException;
import java.io.IOException;
import org.junit.After;
import org.junit.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public class JwtAuthenticationFilterTest {

    private static final String SECRET = "test-secret-test-secret-test-secret-123";

    private final JwtService jwtService = new JwtService(SECRET, 60);
    private final JwtAuthenticationFilter filter = new JwtAuthenticationFilter(jwtService);

    @After
    public void clearContext() {
        SecurityContextHolder.clearContext();
    }

    private void runFilter(String authorizationHeader) throws ServletException, IOException {
        MockHttpServletRequest request = new MockHttpServletRequest();
        if (authorizationHeader != null) {
            request.addHeader("Authorization", authorizationHeader);
        }
        filter.doFilter(request, new MockHttpServletResponse(), new MockFilterChain());
    }

    @Test
    public void doFilter_validToken_setsUserIdAndRole() throws Exception {
        String token = jwtService.generateToken(5L, Role.ADMIN);

        runFilter("Bearer " + token);

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        assertEquals(5L, auth.getPrincipal());
        assertEquals("ROLE_ADMIN", auth.getAuthorities().iterator().next().getAuthority());
    }

    @Test
    public void doFilter_noHeader_leavesRequestUnauthenticated() throws Exception {
        runFilter(null);

        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }

    @Test
    public void doFilter_invalidToken_leavesRequestUnauthenticated() throws Exception {
        runFilter("Bearer not-a-real-token");

        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }
}