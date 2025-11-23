package org.equipment.utils;

import org.equipment.models.User;

/**
 * A utility class to store and manage the currently logged-in user
 * throughout the JavaFX application.
 */
public class UserSession {

    private static User currentUser;

    // Private constructor to prevent object creation
    private UserSession() {}

    /**
     * Sets the current logged-in user.
     *
     * @param user the User object representing the logged-in user
     */
    public static void setCurrentUser(User user) {
        currentUser = user;
    }

    /**
     * Gets the current logged-in user.
     *
     * @return the User object or null if no user is logged in
     */
    public static User getCurrentUser() {
        return currentUser;
    }

    /**
     * Checks whether a user is currently logged in.
     *
     * @return true if a user is logged in, false otherwise
     */
    public static boolean isLoggedIn() {
        return currentUser != null;
    }

    /**
     * Clears the current user session (used during logout).
     */
    public static void clearSession() {
        currentUser = null;
    }
}
