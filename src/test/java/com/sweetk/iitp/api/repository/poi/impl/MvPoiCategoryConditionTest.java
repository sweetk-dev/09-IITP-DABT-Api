package com.sweetk.iitp.api.repository.poi.impl;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/** 이동형 POI 카테고리 조건 — PreparedStatement 에서 바인딩 자리로 오해되는 '?' 연산자를 쓰지 않는다 */
class MvPoiCategoryConditionTest {

    @Test
    void 카테고리_조건은_jsonb_exists_로_만든다() {
        String c = MvPoiRepositoryImpl.categoryCondition("tourist_spot");
        assertThat(c).isEqualTo("jsonb_exists(search_filter_json->'search_filter', 'tourist_spot')");
        assertThat(c).doesNotContain("?");
    }

    @Test
    void 따옴표는_이스케이프한다() {
        assertThat(MvPoiRepositoryImpl.categoryCondition("a'b")).endsWith(", 'a''b')");
    }
}
