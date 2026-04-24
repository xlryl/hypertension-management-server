package com.company.hypertension.security;

public final class RequestPacketContext {

    private static final ThreadLocal<String> SESSION_KEY_HOLDER = new ThreadLocal<>();
    private static final ThreadLocal<Boolean> ENCRYPTED_REQUEST_HOLDER = ThreadLocal.withInitial(() -> Boolean.FALSE);

    private RequestPacketContext() {
    }

    public static void setSessionKey(String sessionKey) {
        SESSION_KEY_HOLDER.set(sessionKey);
    }

    public static String getSessionKey() {
        return SESSION_KEY_HOLDER.get();
    }

    public static void markEncryptedRequest(boolean encrypted) {
        ENCRYPTED_REQUEST_HOLDER.set(encrypted);
    }

    public static boolean isEncryptedRequest() {
        return Boolean.TRUE.equals(ENCRYPTED_REQUEST_HOLDER.get());
    }

    public static void clear() {
        SESSION_KEY_HOLDER.remove();
        ENCRYPTED_REQUEST_HOLDER.remove();
    }
}
