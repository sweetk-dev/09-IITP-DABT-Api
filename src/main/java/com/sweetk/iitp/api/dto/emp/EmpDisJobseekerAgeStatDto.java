package com.sweetk.iitp.api.dto.emp;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "장애인 구직자 집계 — 표 A 칸 (시도 × 장애유형 × 중증여부 × 연령대)")
public class EmpDisJobseekerAgeStatDto {
    @Schema(description = "희망 시도 (17개 시도 약칭, 시도를 특정하지 않은 희망지역은 '전국·기타')", example = "경기")
    private String sido;
    @Schema(description = "장애유형", example = "지체장애")
    private String disabilityType;
    @Schema(description = "중증여부", example = "중증")
    private String severity;
    @Schema(description = "연령대 (10세 단위)", example = "30대")
    private String ageGroup;
    @Schema(description = "인원. 가린 칸(countText 가 '5 미만' 또는 '비공개')은 null", example = "128", nullable = true)
    private Long count;
    @Schema(description = "인원 표시: 숫자, '5 미만'(1~4명), '비공개'(다른 칸 역산을 막으려고 가린 칸)", example = "128")
    private String countText;
}
