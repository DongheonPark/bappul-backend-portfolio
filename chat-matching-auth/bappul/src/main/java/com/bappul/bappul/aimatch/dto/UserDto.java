package com.bappul.bappul.aimatch.dto;

import java.util.List;

public record UserDto(
    String user_id,
    String start_time,
    String end_time,
    List<String> menu_pref,
    int duration_min,
    String grade,     // ★ Integer -> String으로 변경됨
    String department, 
    String gender,     
    double wait_min,   
    String venue
) {}