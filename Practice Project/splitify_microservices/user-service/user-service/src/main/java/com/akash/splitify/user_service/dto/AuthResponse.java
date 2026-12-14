package com.akash.splitify.user_service.dto;

public class AuthResponse {

    private String token;
    private UserRequest user;

    public AuthResponse() {
    }

    public AuthResponse(String token, UserRequest user) {
        this.token = token;
        this.user = user;
    }

    public String getToken() {
        return token;
    }

    public void setToken(String token) {
        this.token = token;
    }

    public UserRequest getUser() {
        return user;
    }

    public void setUser(UserRequest user) {
        this.user = user;
    }
}
