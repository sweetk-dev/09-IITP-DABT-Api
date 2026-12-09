package com.sweetk.iitp.api.dto;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.sweetk.iitp.api.dto.common.ErrInfoDto;
import com.sweetk.iitp.api.dto.common.PageRes;
import com.sweetk.iitp.api.dto.poi.PoiPublicToilet;
import com.sweetk.iitp.api.dto.poi.PoiPublicToiletLocation;
import com.sweetk.iitp.api.exception.ErrorCode;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageRequest;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 응답 JSON 의 모양(항목 이름·순서)이 라이브러리 버전에 따라 달라지지 않는지 확인한다.
 */
class ResponseJsonShapeTest {

    private final ObjectMapper mapper = JsonMapper.builder()
            .findAndAddModules()
            .build();

    private static List<String> names(JsonNode node) {
        List<String> out = new ArrayList<>();
        node.fieldNames().forEachRemaining(out::add);
        return out;
    }

    @Test
    void pageResKeepsDeclaredOrder() {
        JsonNode node = mapper.valueToTree(new PageRes<>(List.of("a"), PageRequest.of(0, 5), 1L));
        assertEquals(List.of("content", "page", "size", "total"), names(node));
    }

    @Test
    void errorInfoKeepsDeclaredOrder() {
        JsonNode node = mapper.valueToTree(ErrInfoDto.of(ErrorCode.values()[0], "detail"));
        assertEquals(List.of("code", "message", "details"), names(node));
    }

    @Test
    void publicToiletHasOnlyDeclaredNames() {
        for (Object dto : List.of(new PoiPublicToilet(), new PoiPublicToiletLocation())) {
            List<String> keys = names(mapper.valueToTree(dto));
            assertTrue(keys.contains("m_toilet_count") || keys.stream().anyMatch(k -> k.contains("toilet_count")), keys.toString());
            // getter 이름에서 만들어지는 항목(mtoiletCount, fchildToiletCount 등)이 섞이지 않는다
            assertFalse(keys.stream().anyMatch(k -> k.matches("^[mf][a-z]+[A-Z].*")), keys.toString());
            assertEquals(keys.size(), keys.stream().distinct().count());
        }
        assertEquals(33, names(mapper.valueToTree(new PoiPublicToilet())).size());
        assertEquals(34, names(mapper.valueToTree(new PoiPublicToiletLocation())).size());
    }
}
