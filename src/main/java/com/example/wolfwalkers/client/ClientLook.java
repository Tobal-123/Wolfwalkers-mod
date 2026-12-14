package com.example.wolfwalkers.client;

/** The look this client's player has chosen (kept in sync with the server). No client-only imports on purpose. */
public final class ClientLook {
    public static int coat = 0;
    public static int eyes = 0;

    private ClientLook() {}

    public static void set(int coat, int eyes) {
        ClientLook.coat = coat;
        ClientLook.eyes = eyes;
    }
}
