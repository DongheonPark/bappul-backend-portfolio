package com.bappul.bappul.aimatch.dto;

public record RecommendRequest(
    int top_k,
    UserDto new_user // UserDto를 내부에 포함
) {}