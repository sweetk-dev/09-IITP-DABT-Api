package com.sweetk.iitp.api.controller.v1.poi;

import com.sweetk.iitp.api.constant.ApiConstants;
import com.sweetk.iitp.api.constant.poi.MvPoiCategoryType;
import com.sweetk.iitp.api.dto.common.ApiResDto;
import com.sweetk.iitp.api.dto.common.PageReq;
import com.sweetk.iitp.api.dto.common.PageRes;
import com.sweetk.iitp.api.dto.poi.MvPoi;
import com.sweetk.iitp.api.dto.poi.MvPoiLocation;
import com.sweetk.iitp.api.dto.poi.MvPoiSearchCatReq;
import com.sweetk.iitp.api.dto.poi.MvPoiSearchLocReq;
import com.sweetk.iitp.api.exception.BusinessException;
import com.sweetk.iitp.api.exception.ErrorCode;
import com.sweetk.iitp.api.service.poi.MvPoiReadService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Slf4j
@RestController
@RequestMapping(ApiConstants.ApiPath.API_V1_POI)
@RequiredArgsConstructor
@Tag(name = "이동형 - 관광 POI API V1", description = "이동형 - 관광 POI API ")
public class MvPoiController {

    private final MvPoiReadService mvPoiReadService;

    @GetMapping("/{poiId}")
    @Operation(
        summary = "이동형 POI 상세 조회",
        description = "이동형 POI ID로 상세 정보 조회"
    )
    public ResponseEntity<ApiResDto<MvPoi>> getPoiById(
            @Parameter(description = "POI ID", required = true)
            @PathVariable Long poiId,
            HttpServletRequest request) {
        
        return mvPoiReadService.findById(poiId)
                .map(poi -> ResponseEntity.ok(ApiResDto.success(poi)))
                .orElseThrow(()->new BusinessException(ErrorCode.POI_NOT_FOUND));
    }

    @GetMapping("/category/{categoryType}")
    @Operation(
            summary = "이동형 POI 카테고리별 조회(all)",
            description = "카테고리 유형별로 이동형 POI를 조회(all)"
    )
    public ResponseEntity<ApiResDto<List<MvPoi>>> getPoiByCategory(
            @Parameter(description = "카테고리 유형", required = true,
                    example = "tourist_spot",
                    schema = @Schema(allowableValues = {"tourist_spot", "restaurant", "shopping", "accommodation"}))
            @PathVariable MvPoiCategoryType categoryType,
            @Valid @ParameterObject PageReq page,
            HttpServletRequest request) {
        try {
            List<MvPoi> result = mvPoiReadService.getPoiByCategoryType(categoryType.getCode());
            return ResponseEntity.ok(ApiResDto.success(result));
        } catch (BusinessException e) {
            // 입력 오류(400)·없는 자료(404) 등은 그대로 내보낸다. 아래 Exception 처리에 걸리면 모두 500 이 된다
            throw e;
        } catch (Exception e) {
            log.error("[{}] : {}", request.getRequestURI(), e.getMessage());
            throw new BusinessException(ErrorCode.INTERNAL_SERVER_ERROR);
        }
    }

    @GetMapping("/category/{categoryType}/paging")
    @Operation(
        summary = "이동형 POI 카테고리별 조회(paging)",
        description = "카테고리 유형별로 이동형 POI를 조회(paging)"
    )
    public ResponseEntity<ApiResDto<PageRes<MvPoi>>> getPoiByCategoryPaging(
              @Parameter(description = "카테고리 유형", required = true,
             example = "tourist_spot",
             schema = @Schema(allowableValues = {"tourist_spot", "restaurant", "shopping", "accommodation"}))
              @PathVariable MvPoiCategoryType categoryType,
              @Valid @ParameterObject PageReq page,
              HttpServletRequest request) {
        try {
            PageRes<MvPoi> result = mvPoiReadService.getPoiByCategoryTypePaging(categoryType.getCode(), page);
            return ResponseEntity.ok(ApiResDto.success(result));
        } catch (BusinessException e) {
            // 입력 오류(400)·없는 자료(404) 등은 그대로 내보낸다. 아래 Exception 처리에 걸리면 모두 500 이 된다
            throw e;
        } catch (Exception e) {
            log.error("[{}] : {}", request.getRequestURI(), e.getMessage());
            throw new BusinessException(ErrorCode.INTERNAL_SERVER_ERROR);
        }
    }

    @GetMapping("/search")
    @Operation(
            summary = "이동형 POI 카테고리 검색 조회(all)",
            description = "이동형 POI 카테고리 검색 조회(all)"
    )
    public ResponseEntity<ApiResDto<List<MvPoi>>> searchByCategory(
            @Valid @ParameterObject PageReq page,
            @Valid @ParameterObject MvPoiSearchCatReq searchKeys,
            HttpServletRequest request) {

        List<MvPoi> searchRet = null;

        try {
            //검색 키워드 확인
            if (searchKeys == null) {
                searchRet = mvPoiReadService.getAllPoi();
            } else {
                searchRet = mvPoiReadService.getPoiByCategory(searchKeys);
            }

            log.debug("[{}] : {}", request.getRequestURI(), searchKeys.toString());
            return ResponseEntity.ok(ApiResDto.success(searchRet));
        } catch (BusinessException e) {
            // 입력 오류(400)·없는 자료(404) 등은 그대로 내보낸다. 아래 Exception 처리에 걸리면 모두 500 이 된다
            throw e;
        } catch (Exception e) {
            log.error("[{}] : {}", request.getRequestURI(), e.getMessage());
            throw new BusinessException(ErrorCode.INTERNAL_SERVER_ERROR);
        }
    }


    @GetMapping("/search/paging")
    @Operation(
            summary = "이동형 POI 카테고리 검색 조회 (paging)",
            description = "이동형 POI 카테고리 검색 조회 (paging)"
    )
    public ResponseEntity<ApiResDto<PageRes<MvPoi>>> searchByCategoryPaging(
            @Valid @ParameterObject PageReq page,
            @Valid @ParameterObject MvPoiSearchCatReq searchKeys,
            HttpServletRequest request) {

        PageRes<MvPoi> searchRet = null;

        try {
            //검색 키워드 확인
            if (searchKeys == null) {
                searchRet = mvPoiReadService.getAllPoiPaging(page);
            } else {
                searchRet = mvPoiReadService.getPoiByCategoryPaging(searchKeys, page);
            }

            log.debug("[{}] : {}", request.getRequestURI(), searchKeys.toString());
            return ResponseEntity.ok(ApiResDto.success(searchRet));
        } catch (BusinessException e) {
            // 입력 오류(400)·없는 자료(404) 등은 그대로 내보낸다. 아래 Exception 처리에 걸리면 모두 500 이 된다
            throw e;
        } catch (Exception e) {
            log.error("[{}] : {}", request.getRequestURI(), e.getMessage());
            throw new BusinessException(ErrorCode.INTERNAL_SERVER_ERROR);
        }
    }


    @GetMapping("/search/location")
    @Operation(
            summary = "이동형 POI 위치기반 검색 조회(all)",
            description = "이동형 POI 위치기반 검색 조회(all):"
    )
    public ResponseEntity<ApiResDto<List<MvPoiLocation>>> searchByLocation(
            @Valid @ParameterObject MvPoiSearchLocReq searchKeys,
            HttpServletRequest request ) {

        log.debug("[{}] : {}", request.getRequestURI(), searchKeys.toString() );

        List<MvPoiLocation> searchRet = mvPoiReadService.getPoiByLocation( searchKeys );

        return ResponseEntity.ok(ApiResDto.success(searchRet));
    }


    @GetMapping("/search/location/paging")
    @Operation(
            summary = "이동형 POI 위치기반 검색 조회(paging)",
            description = "이동형 POI 위치기반 검색 조회 (paging)"
    )
    public ResponseEntity<ApiResDto<PageRes<MvPoiLocation>>> searchByLocationPaging(
            @Valid @ParameterObject PageReq page,
            @Valid @ParameterObject MvPoiSearchLocReq searchKeys,
            HttpServletRequest request ) {

        log.debug("[{}] : {}", request.getRequestURI(), searchKeys.toString() );

        PageRes<MvPoiLocation> searchRet = mvPoiReadService.getPoiByLocationPaging( searchKeys, page );

        return ResponseEntity.ok(ApiResDto.success(searchRet));
    }
} 