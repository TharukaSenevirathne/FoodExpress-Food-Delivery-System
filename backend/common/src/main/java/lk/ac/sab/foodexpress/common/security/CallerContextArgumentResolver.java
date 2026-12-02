package lk.ac.sab.foodexpress.common.security;

import jakarta.servlet.http.HttpServletRequest;
import lk.ac.sab.foodexpress.common.web.AccessDeniedException;
import org.springframework.core.MethodParameter;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

/**
 * Lets any controller declare {@code CallerContext caller} as a parameter and
 * receive the identity the gateway forwarded.
 *
 * If the headers are absent the request never passed through the gateway's JWT
 * filter, so it is rejected rather than treated as anonymous.
 */
public class CallerContextArgumentResolver implements HandlerMethodArgumentResolver {

    @Override
    public boolean supportsParameter(MethodParameter parameter) {
        return CallerContext.class.equals(parameter.getParameterType());
    }

    @Override
    public Object resolveArgument(MethodParameter parameter,
                                  ModelAndViewContainer mavContainer,
                                  NativeWebRequest webRequest,
                                  WebDataBinderFactory binderFactory) {

        HttpServletRequest request = webRequest.getNativeRequest(HttpServletRequest.class);
        if (request == null) {
            throw new AccessDeniedException("Authentication is required for this endpoint");
        }

        String userId = request.getHeader("X-User-Id");
        String email = request.getHeader("X-User-Email");
        String role = request.getHeader("X-User-Role");

        if (userId == null || role == null) {
            throw new AccessDeniedException(
                    "Authentication is required. Send 'Authorization: Bearer <token>' to the API gateway on port 8080.");
        }

        try {
            return new CallerContext(Long.valueOf(userId), email, UserRole.valueOf(role));
        } catch (IllegalArgumentException ex) {
            throw new AccessDeniedException("The identity forwarded by the gateway is not valid");
        }
    }
}
