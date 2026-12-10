package com.sweetk.iitp.api.util;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * 조건을 덧붙여 만드는 조회문의 바인딩 값 모음.
 *
 * <p>검색어·코드 같은 요청 값은 조회문 문자열에 넣지 않고 {@code ?} 자리로 두며, 값은 여기에 순서대로 쌓았다가
 * {@link #prepare(Connection, String, int)} 에서 한 번에 바인딩한다. 조건을 덧붙이는 순서와 값을 쌓는 순서가
 * 같아야 한다.</p>
 */
public final class SqlParams {
    private final List<Object> values = new ArrayList<>();

    /** 값을 쌓는다. */
    public SqlParams add(Object value) {
        values.add(value);
        return this;
    }

    /** 부분 일치 검색어({@code LIKE ?} 자리)를 쌓는다. */
    public SqlParams addContains(String value) {
        values.add("%" + value + "%");
        return this;
    }

    public int size() {
        return values.size();
    }

    /**
     * 조회문을 준비하고 쌓아 둔 값을 {@code startIndex} 번째 자리부터 바인딩한다.
     * 조회문 앞쪽에 따로 바인딩하는 자리(거리 계산의 경도·위도 등)가 있으면 그 다음 번호를 준다.
     */
    public PreparedStatement prepare(Connection conn, String sql, int startIndex) throws SQLException {
        PreparedStatement ps = conn.prepareStatement(sql);
        try {
            int index = startIndex;
            for (Object value : values) {
                ps.setObject(index++, value);
            }
            return ps;
        } catch (SQLException | RuntimeException e) {
            ps.close();
            throw e;
        }
    }
}
