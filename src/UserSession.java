public class UserSession {
    private static String userDocId;
    private static String userName;
    private static long userId;

    private UserSession() {
    }

    public static void setSession(String docId, String name, long numericUserId) {
        userDocId = docId;
        userName = name;
        userId = numericUserId;
    }

    public static void clearSession() {
        userDocId = null;
        userName = null;
        userId = 0L;
    }

    public static String getUserDocId() {
        return userDocId;
    }

    public static String getUserName() {
        return userName;
    }

    public static long getUserId() {
        return userId;
    }
}