package lk.ac.sab.foodexpress.common.security;

import lk.ac.sab.foodexpress.common.web.AccessDeniedException;

import java.util.Arrays;
import java.util.Objects;

/**
 * Who is making the current request.
 *
 * A service never parses a JWT itself. The gateway validated the token and forwarded
 * the identity as X-User-Id / X-User-Email / X-User-Role headers; this record is the
 * typed view of those headers that controllers receive as a method argument.
 *
 * @see CallerContextArgumentResolver
 */
public record CallerContext(Long userId, String email, UserRole role) {

    public boolean isAdmin() {
        return role == UserRole.ADMIN;
    }

    public boolean hasRole(UserRole... allowed) {
        return Arrays.asList(allowed).contains(role);
    }

    /** Throw 403 unless the caller holds one of the given roles. */
    public CallerContext requireRole(UserRole... allowed) {
        if (!hasRole(allowed)) {
            throw new AccessDeniedException("This action requires role "
                    + Arrays.toString(allowed) + " but the caller is " + role);
        }
        return this;
    }

    /**
     * Throw 403 unless the caller owns the record, administrators being exempt.
     * Used, for example, so a customer can only read their own orders.
     */
    public CallerContext requireSelfOrAdmin(Long ownerId) {
        if (!isAdmin() && !Objects.equals(userId, ownerId)) {
            throw new AccessDeniedException("You may only access your own records");
        }
        return this;
    }
}
