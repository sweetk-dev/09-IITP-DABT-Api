package com.sweetk.iitp.api.controller.v1.emp;

import com.sweetk.iitp.api.dto.emp.EmpDisJobseekerAgeStatDto;
import com.sweetk.iitp.api.dto.emp.EmpDisJobseekerRegionStatDto;
import com.sweetk.iitp.api.dto.emp.EmpDisJobseekerStatRes;
import com.sweetk.iitp.api.exception.GlobalExceptionHandler;
import com.sweetk.iitp.api.service.emp.EmpDisJobseekerStatService;
import com.sweetk.iitp.api.service.emp.EmpDisReadService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** 구직자 집계 API 의 요청·응답 형식 (서비스는 고정 응답) */
class EmpDisControllerJobseekerStatTest {

    private static final String BASE = "/api/v1/emp/job/seeker";

    private EmpDisJobseekerStatService statService;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        statService = mock(EmpDisJobseekerStatService.class);
        mvc = MockMvcBuilders.standaloneSetup(new EmpDisController(mock(EmpDisReadService.class), statService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
        LocalDate d = LocalDate.of(2025, 12, 31);
        when(statService.getAgeTable(any(), any(), any(), any())).thenReturn(new EmpDisJobseekerStatRes<>(d, "규칙",
                List.of(new EmpDisJobseekerAgeStatDto("경기", "지체장애", "중증", "30대", 128L, "128"),
                        new EmpDisJobseekerAgeStatDto("경기", "지체장애", "중증", "90대", null, "5 미만"))));
        when(statService.getRegionTable(any(), any(), any(), any())).thenReturn(new EmpDisJobseekerStatRes<>(d, "규칙",
                List.of(new EmpDisJobseekerRegionStatDto("경기", "안양시", "지체장애", "중증", null, "비공개"))));
    }

    @Test
    void 연령대_표는_가린_칸의_인원을_null_로_내보내고_합계가_없다() throws Exception {
        mvc.perform(get(BASE + "/stats/age"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.items.length()").value(2))
                .andExpect(jsonPath("$.data.items[0].count").value(128))
                .andExpect(jsonPath("$.data.items[1].count").isEmpty())
                .andExpect(jsonPath("$.data.items[1].countText").value("5 미만"))
                .andExpect(jsonPath("$.data.total").doesNotExist())
                .andExpect(jsonPath("$.data.totalCount").doesNotExist())
                .andExpect(jsonPath("$.data.items[0].regDate").doesNotExist())
                .andExpect(jsonPath("$.data.items[0].jobType").doesNotExist());
        verify(statService).getAgeTable(isNull(), isNull(), isNull(), isNull());
    }

    @Test
    void 시군구_표와_조회_조건_전달() throws Exception {
        mvc.perform(get(BASE + "/stats/sigungu")
                        .param("baseDt", "2024-12-31").param("sido", "경기도")
                        .param("disabilityType", "지체장애").param("severity", "중증"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[0].sigungu").value("안양시"))
                .andExpect(jsonPath("$.data.items[0].countText").value("비공개"));
        verify(statService).getRegionTable(eq(LocalDate.of(2024, 12, 31)), eq("경기도"), eq("지체장애"), eq("중증"));
    }

    @Test
    void 판_기준일_형식이_틀리면_400() throws Exception {
        for (String bad : List.of("2025-02-30", "20251231", "2025-12-31T00:00", "+2025-12-31")) {
            mvc.perform(get(BASE + "/stats/age").param("baseDt", bad)).andExpect(status().isBadRequest());
            mvc.perform(get(BASE + "/stats/sigungu").param("baseDt", bad)).andExpect(status().isBadRequest());
        }
        verify(statService, never()).getAgeTable(any(), any(), any(), any());
    }

    @Test
    void 개별_레코드_조회_경로는_없다() throws Exception {
        mvc.perform(get(BASE)).andExpect(status().isNotFound());
        mvc.perform(get(BASE).param("page", "0").param("size", "10")).andExpect(status().isNotFound());
    }
}
