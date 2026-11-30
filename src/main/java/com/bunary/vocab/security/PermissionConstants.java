package com.bunary.vocab.security;

import java.util.List;

/**
 * Canonical RBAC permission names stored in the {@code permissions} table and JWT claims.
 */
public final class PermissionConstants {

    private PermissionConstants() {
    }

    public static final String OVERVIEW_VIEW = "OVERVIEW_VIEW";
    public static final String USER_READ = "USER_READ";
    public static final String USER_ROLE_MANAGE = "USER_ROLE_MANAGE";
    public static final String USER_CRYSTAL_ADJUST = "USER_CRYSTAL_ADJUST";
    public static final String WORDSET_MODERATE = "WORDSET_MODERATE";
    public static final String WORDSET_DELETE_ANY = "WORDSET_DELETE_ANY";
    public static final String SHOP_MANAGE = "SHOP_MANAGE";
    public static final String PAYMENT_VIEW = "PAYMENT_VIEW";
    public static final String PACKAGE_MANAGE = "PACKAGE_MANAGE";

    public static final List<String> ALL_ADMIN_PERMISSIONS = List.of(
            OVERVIEW_VIEW,
            USER_READ,
            USER_ROLE_MANAGE,
            USER_CRYSTAL_ADJUST,
            WORDSET_MODERATE,
            WORDSET_DELETE_ANY,
            SHOP_MANAGE,
            PAYMENT_VIEW,
            PACKAGE_MANAGE);
}
