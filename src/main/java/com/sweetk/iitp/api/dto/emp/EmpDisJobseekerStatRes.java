package com.sweetk.iitp.api.dto.emp;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.List;

/**
 * 장애인 구직자 집계표 응답.
 * <p>표 밖의 합계(전체 인원, 시도별 총계 등)는 넣지 않는다. 합계가 함께 공개되면 가린 칸을 빼기로 되살릴 수 있다.</p>
 */
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "장애인 구직자 집계표")
public class EmpDisJobseekerStatRes<T> {
    @Schema(description = "원천 판 기준일 (YYYY-MM-DD). 기록되지 않은 판이면 null", example = "2025-12-31")
    private LocalDate srcBaseDt;
    @Schema(description = "공개 기준 안내",
            example = "1~4명 칸은 '5 미만', 두 표를 맞춰 값이 확정되는 칸은 '비공개'로 표시. 0명 칸과 합계는 제공하지 않음")
    private String disclosureRule;
    @Schema(description = "집계 칸 목록")
    private List<T> items;
}
