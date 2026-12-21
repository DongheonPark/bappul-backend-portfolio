package com.bappul.bappul.aimatch;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
public class MatchingRequestDto {
    
    // user_id는 인증 토큰에서 가져오므로 DTO에서 제외
    
    @JsonProperty("start_time") // ★ JSON의 "start_time"과 매핑
    @NotBlank(message = "시작 시간은 필수입니다.")
    private String startTime;   // 예: "12:10"
    
    @JsonProperty("end_time") // ★ JSON의 "end_time"과 매핑
    @NotBlank(message = "종료 시간은 필수입니다.")
    private String endTime;     // 예: "12:50"
    
    @JsonProperty("menu_pref") // ★ JSON의 "menu_pref"와 매핑
    @NotNull(message = "선호 메뉴는 필수입니다.")
    private List<String> menuPref; // 선호 메뉴 리스트 (예: ["라면", "비빔라면"])
    
    @JsonProperty("duration_min") // ★ JSON의 "duration_min"과 매핑
    @Min(value = 10, message = "최소 식사 시간은 10분 이상이어야 합니다.")
    private int durationMin;    // 예상 식사 시간 (분)
    
    @JsonProperty("wait_min") // ★ JSON의 "wait_min"과 매핑
    @Min(value = 0, message = "대기 시간은 0분 이상이어야 합니다.")
    private double waitMin;     // ★ 타입 변경: int -> double (소수점 대기 시간 처리를 위해)

    @NotBlank(message = "희망 장소는 필수입니다.")
    private String venue;       // 희망 장소 (예: "바비든든")
}
