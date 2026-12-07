package com.abilitydiscs.client;

/** Values last received from the server (falls back to defaults until the first sync). */
public final class ClientState {
    public static final float DEFAULT_DAMAGE = 4.0f;
    public static float damage = DEFAULT_DAMAGE;

    private ClientState() {}
}
