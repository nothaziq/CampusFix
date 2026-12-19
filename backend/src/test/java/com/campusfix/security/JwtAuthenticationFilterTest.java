package com.campusfix.security;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.campusfix.entity.Admin;
import com.campusfix.entity.Role;
import com.campusfix.entity.Staff;
import com.campusfix.entity.Student;
import com.campusfix.repository.UserRepository;
import jakarta.servlet.ServletException;
import java.io.IOException;
import java.util.Optional;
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
    private final UserRepository users = mock(UserRepository.class);
    private final JwtAuthenticationFilter filter = new JwtAuthenticationFilter(jwtService, users);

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
    public void doFilter_validTokenOfActiveUser_setsUserIdAndRole() throws Exception {
        when(users.findById(5L)).thenReturn(Optional.of(
                new Admin("Campus Admin", "admin@example.edu", "hash", 1)));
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

    @Test
    public void doFilter_validTokenOfUnknownUser_leavesRequestUnauthenticated() throws Exception {
        when(users.findById(99999999L)).thenReturn(Optional.empty());
        String token = jwtService.generateToken(99999999L, Role.ADMIN);

        runFilter("Bearer " + token);

        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }

    @Test
    public void doFilter_validTokenOfDeactivatedUser_leavesRequestUnauthenticated()
            throws Exception {
        Staff staff = new Staff("Bilal Ahmed", "bilal@example.edu", "hash", "E-1", "Plumbing");
        staff.deactivate();
        when(users.findById(7L)).thenReturn(Optional.of(staff));
        String token = jwtService.generateToken(7L, Role.STAFF);

        runFilter("Bearer " + token);

        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }

    @Test
    public void doFilter_roleInTokenDiffersFromAccount_usesTheAccountRole() throws Exception {
        when(users.findById(3L)).thenReturn(Optional.of(
                new Student("Ayesha Khan", "ayesha@example.edu", "hash", "242001", "BSSE", 5)));
        String token = jwtService.generateToken(3L, Role.ADMIN);

        runFilter("Bearer " + token);

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        assertEquals("ROLE_STUDENT", auth.getAuthorities().iterator().next().getAuthority());
    }
}