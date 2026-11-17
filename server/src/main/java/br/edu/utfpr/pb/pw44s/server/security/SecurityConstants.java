package br.edu.utfpr.pb.pw44s.server.security;


public final class SecurityConstants {
    private SecurityConstants() {}
    public static final String SECRET = System.getenv().getOrDefault("JWT_SECRET", "chave-local-apenas-para-desenvolvimento-pinkchic-2026");
    public static final long EXPIRATION_TIME = 3_600_000;
    public static final String TOKEN_PREFIX = "Bearer ";
    public static final String HEADER_STRING = "Authorization";
}
