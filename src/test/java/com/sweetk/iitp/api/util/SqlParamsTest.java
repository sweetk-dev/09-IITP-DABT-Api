package com.sweetk.iitp.api.util;

import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** 조건 값 바인딩 — 쌓은 순서대로, 지정한 자리부터 */
class SqlParamsTest {

    @Test
    void 쌓은_순서대로_시작_자리부터_바인딩한다() throws SQLException {
        Connection conn = mock(Connection.class);
        PreparedStatement ps = mock(PreparedStatement.class);
        String sql = "SELECT 1 WHERE a = ? AND b LIKE ? AND c = ?";
        when(conn.prepareStatement(sql)).thenReturn(ps);

        new SqlParams().add("11").addContains("역'; --").add(3).bind(conn.prepareStatement(sql), 3);

        InOrder order = inOrder(ps);
        order.verify(ps).setObject(3, "11");
        order.verify(ps).setObject(4, "%역'; --%");
        order.verify(ps).setObject(5, 3);
    }

    @Test
    void 바인딩에_실패하면_준비한_조회문을_닫는다() throws SQLException {
        Connection conn = mock(Connection.class);
        PreparedStatement ps = mock(PreparedStatement.class);
        when(conn.prepareStatement("SELECT 1 WHERE a = ?")).thenReturn(ps);
        doThrow(new SQLException("bind")).when(ps).setObject(anyInt(), any());

        assertThatThrownBy(() -> new SqlParams().add("x").bind(conn.prepareStatement("SELECT 1 WHERE a = ?"), 1))
                .isInstanceOf(SQLException.class);
        verify(ps).close();
    }
}
