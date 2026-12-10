package com.sweetk.iitp.api.controller.v1.basic;


import org.springframework.dao.DataAccessException;
import com.sweetk.iitp.api.util.StatYearParam;
import com.sweetk.iitp.api.constant.ApiConstants;
import com.sweetk.iitp.api.dto.basic.StatDataRes;
import com.sweetk.iitp.api.dto.basic.StatInfo;
import com.sweetk.iitp.api.dto.common.ApiResDto;
import com.sweetk.iitp.api.exception.BusinessException;
import com.sweetk.iitp.api.exception.ErrorCode;
import com.sweetk.iitp.api.service.basic.BasicHousingReadService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;


/**
 * 기초-주거 자립 현황 API Controller
 */
@Slf4j
@RestController
@RequestMapping(ApiConstants.ApiPath.API_V1_BASIC_HOUSING)
@RequiredArgsConstructor
@Validated
@Tag(name = "기초-주거 자립 현황 API V1", description = "기초-주거 자립 현황 OpenApi V1")
public class BasicHousingController extends BasicBaseController {

    private final BasicHousingReadService housingReadService;


    /*******************************
     * 신규등록 장애인현황
     *******************************/

    @GetMapping("/reg/new/info")
    @Operation(
            summary = "신규등록 장애인현황 통계 정보 조회",
            description = "신규등록 장애인현황 통계 정보 조회"
    )
    public ResponseEntity<ApiResDto<StatInfo>> getHousingRegNewInfo(
            HttpServletRequest request) {
            StatInfo statinfo = housingReadService.getHousingRegNewInfo();
            return ResponseEntity.ok(ApiResDto.success(statinfo));
    }


    @GetMapping("/reg/new/latest")
    @Operation(
            summary = "신규등록 장애인현황 조회(최신)",
            description = "신규등록 장애인현황 조회. (최대 10년) 예) from(옵션)~to(옵션), default는 최종 3개년"
    )
    public ResponseEntity<ApiResDto<StatDataRes>> getHousingRegNewLatest(
            @Parameter(name = "from", description = "(옵션) 통계 조회 시작 연도  (최대: 10년 조회)", example = "2019")
            @RequestParam(required = false)
            Integer from,
            @Parameter(name = "to", description = "(옵션) 통계 조회 끝 연도  (최대: 10년 조회)", example = "2022")
            @RequestParam(required = false)
            Integer to,
            HttpServletRequest request) {

            StatYearParam.check(from, to);
            StatDataRes statDataRes = housingReadService.getHousingRegNewLatest(from, to);
            return ResponseEntity.ok(ApiResDto.success(statDataRes));
    }

    @GetMapping("/reg/new/{statYear}")
    @Operation(
            summary = "해당 연도의  신규등록 장애인현황 조회(연도)",
            description = "해당 연도의 신규등록 장애인현황 조회"
    )
    public ResponseEntity<ApiResDto<StatDataRes>> getHousingRegNewYear(
            @Parameter(name = "statYear", description = "통계 연도", required = true, example = "2024")
            @PathVariable
            Integer statYear,
            HttpServletRequest request) {

            StatDataRes statDataRes = housingReadService.getHousingRegNewYear(statYear);
            return ResponseEntity.ok(ApiResDto.success(statDataRes));
    }



    /*******************************
     * 전국 연령별,장애등급별,성별 등록장애인수
     *******************************/
    @GetMapping("/reg/ageSevGen/info")
    @Operation(
            summary = "전국 연령별,장애등급별,성별 등록장애인수 통계 정보 조회",
            description = "전국 연령별,장애등급별,성별 등록장애인수 통계 정보 조회"
    )
    public ResponseEntity<ApiResDto<StatInfo>> getHousingRegAgeSevGenInfo(
            HttpServletRequest request) {

            StatInfo statinfo = housingReadService.getHousingRegAgeSevGenInfo();
            return ResponseEntity.ok(ApiResDto.success(statinfo));
    }


    @GetMapping("/reg/ageSevGen/latest")
    @Operation(
            summary = "전국 연령별,장애등급별,성별 등록장애인수 조회(최신)",
            description = "전국 연령별,장애등급별,성별 등록장애인수 조회. (최대 10년) 예) from(옵션)~to(옵션), default는 최종 3개년"
    )
    public ResponseEntity<ApiResDto<StatDataRes>> getHousingRegAgeSevGenLatest(
            @Parameter(name = "from", description = "(옵션) 통계 시작 연도 (최대: 10년 조회)", example = "2019")
            @RequestParam(required = false)
            Integer from,
            @Parameter(name = "to", description = "(옵션) 통계 조회 끝 연도  (최대: 10년 조회)", example = "2022")
            @RequestParam(required = false)
            Integer to,
            HttpServletRequest request) {

            StatYearParam.check(from, to);
            StatDataRes statDataRes = housingReadService.getHousingRegAgeSevGenLatest(from, to);
            return ResponseEntity.ok(ApiResDto.success(statDataRes));
    }

    @GetMapping("/reg/ageSevGen/{statYear}")
    @Operation(
            summary = "해당 연도의  전국 연령별,장애등급별,성별 등록장애인수 조회(연도)",
            description = "해당 연도의 전국 연령별,장애등급별,성별 등록장애인수 조회"
    )
    public ResponseEntity<ApiResDto<StatDataRes>> getHousingRegAgeSevGenYear(
            @Parameter(name = "statYear", description = "통계 연도", required = true, example = "2024")
            @PathVariable
            Integer statYear,
            HttpServletRequest request) {

            StatDataRes statDataRes = housingReadService.getHousingRegAgeSevGenYear(statYear);
            return ResponseEntity.ok(ApiResDto.success(statDataRes));
    }


    /*******************************
     * 시도별,장애유형별,장애정도별,성별 등록장애인수
     *******************************/
    @GetMapping("/reg/sidoSevGen/info")
    @Operation(
            summary = "시도별,장애등급별,성별 등록장애인수 통계 정보 조회",
            description = "시도별,장애등급별,성별 등록장애인수 통계 정보 조회"
    )
    public ResponseEntity<ApiResDto<StatInfo>> getHousingRegSidoSevGenInfo(
            HttpServletRequest request) {

        StatInfo statinfo = housingReadService.getHousingRegSidoSevGenInfo();
        return ResponseEntity.ok(ApiResDto.success(statinfo));
    }

    @GetMapping("/reg/sidoSevGen/latest")
    @Operation(
            summary = "시도별,장애등급별,성별 등록장애인수 조회(최신)",
            description = "시도별,장애등급별,성별 등록장애인수 조회. (최대 10년) 예) from(옵션)~to(옵션), default는 최종 3개년"
    )
    public ResponseEntity<ApiResDto<StatDataRes>> getHousingRegSidoASevGenLatest(
            @Parameter(name = "from", description = "(옵션) 통계 시작 연도 (최대: 10년 조회)", example = "2019")
            @RequestParam(required = false)
            Integer from,
            @Parameter(name = "to", description = "(옵션) 통계 조회 끝 연도  (최대: 10년 조회)", example = "2022")
            @RequestParam(required = false)
            Integer to,
            HttpServletRequest request) {

            StatYearParam.check(from, to);
            StatDataRes statDataRes = housingReadService.getHousingRegSidoSevGenLatest(from, to);
            return ResponseEntity.ok(ApiResDto.success(statDataRes));
    }

    @GetMapping("/reg/sidoSevGen/{statYear}")
    @Operation(
            summary = "해당 연도의  시도별,장애등급별,성별 등록장애인수 조회(연도)",
            description = "해당 연도의 시도별,장애등급별,성별 등록장애인수 조회"
    )
    public ResponseEntity<ApiResDto<StatDataRes>> getHousingRegSidoSevGenYear(
            @Parameter(name = "statYear", description = "통계 연도", required = true, example = "2024")
            @PathVariable
            Integer statYear,
            HttpServletRequest request) {

            StatDataRes statDataRes = housingReadService.getHousingRegSidoSevGenYear(statYear);
            return ResponseEntity.ok(ApiResDto.success(statDataRes));
    }


    /*******************************
     * 시군구별,장애정도별,성별 등록장애인수
     *******************************/
    @GetMapping("/reg/sggSevGen/info")
    @Operation(
            summary = "시군구별,장애정도별,성별 등록장애인수 통계 정보 조회",
            description = "시군구별,장애정도별,성별 등록장애인수 통계 정보 조회"
    )
    public ResponseEntity<ApiResDto<StatInfo>> getHousingRegSggSevGenInfo(
            HttpServletRequest request) {

        StatInfo statinfo = housingReadService.getHousingRegSggSevGenInfo();
        return ResponseEntity.ok(ApiResDto.success(statinfo));
    }

    @GetMapping("/reg/sggSevGen/latest")
    @Operation(
            summary = "시군구별,장애정도별,성별 등록장애인수 조회(최신)",
            description = "시군구(일반구)별,장애정도별,성별 등록장애인수 조회(KOSIS 「장애인현황」 DT_11761_N009). 안양시는 만안구·동안구로 나뉘고 시 합계 행이 없다. (최대 10년) 예) from(옵션)~to(옵션), default는 최종 3개년"
    )
    public ResponseEntity<ApiResDto<StatDataRes>> getHousingRegSggSevGenLatest(
            @Parameter(name = "from", description = "(옵션) 통계 시작 연도 (최대: 10년 조회)", example = "2019")
            @RequestParam(required = false)
            Integer from,
            @Parameter(name = "to", description = "(옵션) 통계 조회 끝 연도  (최대: 10년 조회)", example = "2022")
            @RequestParam(required = false)
            Integer to,
            HttpServletRequest request) {

            StatYearParam.check(from, to);
            StatDataRes statDataRes = housingReadService.getHousingRegSggSevGenLatest(from, to);
            return ResponseEntity.ok(ApiResDto.success(statDataRes));
    }

    @GetMapping("/reg/sggSevGen/{statYear}")
    @Operation(
            summary = "해당 연도의  시군구별,장애정도별,성별 등록장애인수 조회(연도)",
            description = "해당 연도의 시군구별,장애정도별,성별 등록장애인수 조회"
    )
    public ResponseEntity<ApiResDto<StatDataRes>> getHousingRegSggSevGenYear(
            @Parameter(name = "statYear", description = "통계 연도", required = true, example = "2024")
            @PathVariable
            Integer statYear,
            HttpServletRequest request) {

            StatDataRes statDataRes = housingReadService.getHousingRegSggSevGenYear(statYear);
            return ResponseEntity.ok(ApiResDto.success(statDataRes));
    }


    /*******************************
     * 일상생활 필요 지원 정도
     *******************************/
    @GetMapping("/life/SuppNeedLvl/info")
    @Operation(
            summary = "일상생활 필요 지원 정도 통계 정보 조회",
            description = "일상생활 필요 지원 정도 통계 정보 조회"
    )
    public ResponseEntity<ApiResDto<StatInfo>> getHousingLifeSuppNeedLvlInfo(
            HttpServletRequest request) {

            StatInfo statinfo = housingReadService.getHousingLifeSuppNeedLvlInfo();
            return ResponseEntity.ok(ApiResDto.success(statinfo));
    }


    @GetMapping("/life/SuppNeedLvl/latest")
    @Operation(
            summary = "일상생활 필요 지원 정도 조회(최신)",
            description = "일상생활 필요 지원 정도 조회. (최대 10년) 예) from(옵션)~to(옵션), default는 최종 3개년"
    )
    public ResponseEntity<ApiResDto<StatDataRes>> getHousingLifeSuppNeedLvlLatest(
            @Parameter(name = "from", description = "(옵션) 통계 시작 연도 (최대: 10년 조회)", example = "2019")
            @RequestParam(required = false)
            Integer from,
            @Parameter(name = "to", description = "(옵션) 통계 조회 끝 연도  (최대: 10년 조회)", example = "2022")
            @RequestParam(required = false)
            Integer to,
            HttpServletRequest request) {

            StatYearParam.check(from, to);
            StatDataRes statDataRes = housingReadService.getHousingLifeSuppNeedLvlLatest(from, to);
            return ResponseEntity.ok(ApiResDto.success(statDataRes));
    }


    @GetMapping("/life/SuppNeedLvl/{statYear}")
    @Operation(
            summary = "해당 연도의 일상생활 필요 지원 정도 조회(연도)",
            description = "해당 연도의 일상생활 필요 지원 정도 조회"
    )
    public ResponseEntity<ApiResDto<StatDataRes>> getHousingLifeSuppNeedLvlYear(
            @Parameter(name = "statYear", description = "통계 연도", required = true, example = "2024")
            @PathVariable
            Integer statYear,
            HttpServletRequest request) {

            StatDataRes statDataRes = housingReadService.getHousingLifeSuppNeedLvlYear(statYear);
            return ResponseEntity.ok(ApiResDto.success(statDataRes));
    }



    /*******************************
     * 주로 지원해주는 사람의 유형
     *******************************/
    @GetMapping("/life/mainCarer/info")
    @Operation(
            summary = "주로 지원해주는 사람의 유형 통계 정보 조회",
            description = "주로 지원해주는 사람의 유형 통계 정보 조회"
    )
    public ResponseEntity<ApiResDto<StatInfo>> getHousingLifeMainCarerInfo(
            HttpServletRequest request) {

            StatInfo statinfo = housingReadService.getHousingLifeMaincarerInfo();
            return ResponseEntity.ok(ApiResDto.success(statinfo));
    }


    @GetMapping("/life/mainCarer/latest")
    @Operation(
            summary = "주로 지원해주는 사람의 유형  조회(최신)",
            description = "주로 지원해주는 사람의 유형 조회. (최대 10년) 예) from(옵션)~to(옵션), default는 최종 3개년"
    )
    public ResponseEntity<ApiResDto<StatDataRes>> getHousingLifeMainCarerLatest(
            @Parameter(name = "from", description = "(옵션) 통계 시작 연도 (최대: 10년 조회)", example = "2019")
            @RequestParam(required = false)
            Integer from,
            @Parameter(name = "to", description = "(옵션) 통계 조회 끝 연도  (최대: 10년 조회)", example = "2022")
            @RequestParam(required = false)
            Integer to,
            HttpServletRequest request) {

            StatYearParam.check(from, to);
            StatDataRes statDataRes = housingReadService.getHousingLifeMaincarerLatest(from, to);
            return ResponseEntity.ok(ApiResDto.success(statDataRes));
    }


    @GetMapping("/life/mainCarer/{statYear}")
    @Operation(
            summary = "해당 연도의 주로 지원해주는 사람의 유형 조회(연도)",
            description = "해당 연도의 주로 지원해주는 사람의 유형 조회"
    )
    public ResponseEntity<ApiResDto<StatDataRes>> getHousingLifeMainCarerYear(
            @Parameter(name = "statYear", description = "통계 연도", required = true, example = "2024")
            @PathVariable
            Integer statYear,
            HttpServletRequest request) {

            StatDataRes statDataRes = housingReadService.getHousingLifeMaincarerYear(statYear);
            return ResponseEntity.ok(ApiResDto.success(statDataRes));
    }



    /*******************************
     * 일상생활 도와주는 사람(1순위)
     *******************************/

    @GetMapping("/life/primCarer/info")
    @Operation(
            summary = "일상생활 도와주는 사람(1순위) 통계 정보 조회",
            description = "일상생활 도와주는 사람(1순위) 통계 정보 조회"
    )
    public ResponseEntity<ApiResDto<StatInfo>> getHousingLifePrimCarerInfo(
            HttpServletRequest request) {

        try {
            StatInfo statinfo = housingReadService.getHousingLifePrimcarerInfo();
            return ResponseEntity.ok(ApiResDto.success(statinfo));
        }
        catch (DataAccessException e) {
            log.error("{} Fail,Error: {}", request.getRequestURI(), e.getMessage(), e);
            throw new BusinessException(ErrorCode.INTERNAL_SERVER_ERROR);
        }
    }


    @GetMapping("/life/primCarer/latest")
    @Operation(
            summary = "일상생활 도와주는 사람(1순위)  조회(최신)",
            description = "일상생활 도와주는 사람(1순위) 조회. (최대 10년) 예) from(옵션)~to(옵션), default는 최종 3개년"
    )
    public ResponseEntity<ApiResDto<StatDataRes>> getHousingLifePrimCarerLatest(
            @Parameter(name = "from", description = "(옵션) 통계 시작 연도 (최대: 10년 조회)", example = "2019")
            @RequestParam(required = false)
            Integer from,
            @Parameter(name = "to", description = "(옵션) 통계 조회 끝 연도  (최대: 10년 조회)", example = "2022")
            @RequestParam(required = false)
            Integer to,
            HttpServletRequest request) {

            StatYearParam.check(from, to);
            StatDataRes statDataRes = housingReadService.getHousingLifePrimcarerLatest(from, to);
            return ResponseEntity.ok(ApiResDto.success(statDataRes));
    }

    @GetMapping("/life/primCarer/{statYear}")
    @Operation(
            summary = "해당 연도의 일상생활 도와주는 사람(1순위) 조회(연도)",
            description = "해당 연도의 일상생활 도와주는 사람(1순위) 조회"
    )
    public ResponseEntity<ApiResDto<StatDataRes>> getHousingLifePrimCarerYear(
            @Parameter(name = "statYear", description = "통계 연도", required = true, example = "2024")
            @PathVariable
            Integer statYear,
            HttpServletRequest request) {

            StatDataRes statDataRes = housingReadService.getHousingLifePrimcarerYear(statYear);
            return ResponseEntity.ok(ApiResDto.success(statDataRes));
    }



    /*******************************
     * 도움받는 분야
     *******************************/

    @GetMapping("/life/suppField/info")
    @Operation(
            summary = "도움받는 분야 통계 정보 조회",
            description = "도움받는 분야 통계 정보 조회"
    )
    public ResponseEntity<ApiResDto<StatInfo>> getHousingLifeSuppFieldInfo(
            HttpServletRequest request) {

            StatInfo statinfo = housingReadService.getHousingLifeSuppFieldInfo();
            return ResponseEntity.ok(ApiResDto.success(statinfo));
    }


    @GetMapping("/life/suppField/latest")
    @Operation(
            summary = "도움받는 분야  조회(최신)",
            description = "도움받는 분야 조회. (최대 10년) 예) from(옵션)~to(옵션), default는 최종 3개년"
    )
    public ResponseEntity<ApiResDto<StatDataRes>> getHousingLifeSuppFieldLatest(
            @Parameter(name = "from", description = "(옵션) 통계 시작 연도 (최대: 10년 조회)", example = "2019")
            @RequestParam(required = false)
            Integer from,
            @Parameter(name = "to", description = "(옵션) 통계 조회 끝 연도  (최대: 10년 조회)", example = "2022")
            @RequestParam(required = false)
            Integer to,
            HttpServletRequest request) {

            StatYearParam.check(from, to);
            StatDataRes statDataRes = housingReadService.getHousingLifeSuppFieldLatest(from, to);
            return ResponseEntity.ok(ApiResDto.success(statDataRes));
    }


    @GetMapping("/life/suppField/{statYear}")
    @Operation(
            summary = "해당 연도의 도움받는 분야 조회(연도)",
            description = "해당 연도의 도움받는 분야 조회"
    )
    public ResponseEntity<ApiResDto<StatDataRes>> getHousingLifeSuppFieldYear(
            @Parameter(name = "statYear", description = "통계 연도", required = true, example = "2024")
            @PathVariable
            Integer statYear,
            HttpServletRequest request) {

            StatDataRes statDataRes = housingReadService.getHousingLifeSuppFieldYear(statYear);
            return ResponseEntity.ok(ApiResDto.success(statDataRes));
    }

}
