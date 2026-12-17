package com.paylink.backend.shared.api;
import jakarta.servlet.FilterChain; import jakarta.servlet.ServletException; import jakarta.servlet.http.*; import org.springframework.beans.factory.annotation.Value; import org.springframework.http.HttpStatus; import org.springframework.stereotype.Component; import org.springframework.web.filter.OncePerRequestFilter; import java.io.IOException; import java.nio.charset.StandardCharsets; import java.security.MessageDigest;
/** Minimal deployment gate for admin endpoints until the project's full identity/role provider is integrated. */
@Component public class AdminApiKeyFilter extends OncePerRequestFilter {
 private final String expected; public AdminApiKeyFilter(@Value("${paylink.security.admin-api-key:}") String expected){this.expected=expected;}
 @Override protected boolean shouldNotFilter(HttpServletRequest request){return !request.getRequestURI().startsWith("/api/admin/");}
 @Override protected void doFilterInternal(HttpServletRequest request,HttpServletResponse response,FilterChain chain)throws ServletException,IOException {String supplied=request.getHeader("X-Admin-Key");if(expected==null||expected.isBlank()){response.sendError(HttpStatus.SERVICE_UNAVAILABLE.value(),"Admin API key is not configured");return;}if(supplied==null||!MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8),supplied.getBytes(StandardCharsets.UTF_8))){response.sendError(HttpStatus.UNAUTHORIZED.value(),"Invalid admin credentials");return;}chain.doFilter(request,response);}
}
