package com.sweetk.iitp.api.controller.v1.poi;

import com.sweetk.iitp.api.exception.BusinessException;
import com.sweetk.iitp.api.exception.ErrorCode;
import com.sweetk.iitp.api.exception.GlobalExceptionHandler;
import com.sweetk.iitp.api.service.poi.PoiTourBfFacilityReadService;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** POI 컨트롤러가 서비스의 입력 오류를 500 으로 바꾸지 않는지 */
class PoiControllerInputErrorTest {

    private MockMvc mvc(PoiTourBfFacilityReadService svc) {
        return MockMvcBuilders.standaloneSetup(new PoiTourBfFacilityController(svc))
                .setControllerAdvice(new GlobalExceptionHandler()).build();
    }

    @Test
    void 검색_조건이_없으면_400과_안내() throws Exception {
        PoiTourBfFacilityReadService svc = mock(PoiTourBfFacilityReadService.class);
        when(svc.getTourBfFacilitiesByCategory(any())).thenThrow(
                new BusinessException(ErrorCode.INVALID_INPUT_VALUE, "검색 조건이 하나 이상 필요합니다."));
        mvc(svc).perform(get("/api/v1/poi/barrier-free/tour/search"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.details").value("검색 조건이 하나 이상 필요합니다."));
    }

    @Test
    void 잘못된_시도_코드는_400() throws Exception {
        PoiTourBfFacilityReadService svc = mock(PoiTourBfFacilityReadService.class);
        when(svc.getTourBfFacilitiesBySido(any())).thenThrow(
                new BusinessException(ErrorCode.INVALID_INPUT_VALUE, "sidoCode(91100000) not valid"));
        mvc(svc).perform(get("/api/v1/poi/barrier-free/tour/sido/91100000")).andExpect(status().isBadRequest());
    }

    @Test
    void 예상하지_못한_오류는_그대로_500() throws Exception {
        PoiTourBfFacilityReadService svc = mock(PoiTourBfFacilityReadService.class);
        when(svc.getTourBfFacilitiesBySido(any())).thenThrow(new RuntimeException("db down"));
        mvc(svc).perform(get("/api/v1/poi/barrier-free/tour/sido/9410000")).andExpect(status().isInternalServerError());
    }

    @Test
    void 정상_조회는_200() throws Exception {
        PoiTourBfFacilityReadService svc = mock(PoiTourBfFacilityReadService.class);
        when(svc.getTourBfFacilitiesBySido(any())).thenReturn(List.of());
        mvc(svc).perform(get("/api/v1/poi/barrier-free/tour/sido/9410000")).andExpect(status().isOk());
    }
}
