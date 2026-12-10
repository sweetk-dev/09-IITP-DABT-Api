package com.sweetk.iitp.api.repository.poi.impl;

import com.sweetk.iitp.api.util.SqlParams;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/** 이동형 POI 카테고리 조건 — 키 존재 여부는 jsonb_exists 로, 키 값은 바인딩으로 */
class MvPoiCategoryConditionTest {

    @Test
    void 카테고리_조건은_jsonb_exists_와_바인딩_자리로_만든다() {
        SqlParams params = new SqlParams();
        String c = MvPoiRepositoryImpl.categoryCondition("tourist_spot", params);
        assertThat(c).isEqualTo("jsonb_exists(search_filter_json->'search_filter', ?)");
        assertThat(params.size()).isEqualTo(1);
    }

    @Test
    void 요청_값은_조회문_문자열에_들어가지_않는다() {
        SqlParams params = new SqlParams();
        String c = MvPoiRepositoryImpl.categoryCondition("a'b) OR 1=1 --", params);
        assertThat(c).doesNotContain("a'b").doesNotContain("OR 1=1");
        assertThat(params.size()).isEqualTo(1);
    }
}
