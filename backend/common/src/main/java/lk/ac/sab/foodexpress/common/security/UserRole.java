package lk.ac.sab.foodexpress.common.security;

/** The four kinds of user in the FoodExpress platform. */
public enum UserRole {
    /** Places orders and writes reviews. */
    CUSTOMER,
    /** Owns one restaurant: manages its menu and accepts or rejects incoming orders. */
    RESTAURANT_OWNER,
    /** Picks orders up and delivers them. */
    RIDER,
    /** Full access: user management, platform reports, service registry. */
    ADMIN
}
