package com.sweetk.iitp.api.repository.emp;

import com.sweetk.iitp.api.repository.support.JdbcReadSupport;
import com.sweetk.iitp.api.service.emp.jobseeker.JobseekerStatCalculator.SourceRow;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * 장애인 구직자 현황(emp_dis_jobseeker_status) 집계용 조회.
 *
 * <p>개별 레코드는 읽어 내보내지 않는다. 원천 판 하나를 (희망지역, 장애유형, 중증여부, 나이)로 묶은 인원만 읽고,
 * 표 만들기와 소수 칸 가리기는 서비스 계층({@code JobseekerStatCalculator})이 한다.</p>
 *
 * <p>판(edition) 선택 규칙은 다른 고용 표와 같다: 기준일을 주면 그 판, 아니면 가장 최근 판.
 * 판 기준일이 하나도 기록되지 않은 상태면 NULL 판(전체)을 하나의 판으로 본다.</p>
 */
@Repository
public class EmpDisJobseekerStatRepository {

    private static final String TABLE = "emp_dis_jobseeker_status";

    private final JdbcReadSupport jdbc;

    public EmpDisJobseekerStatRepository(JdbcReadSupport jdbc) {
        this.jdbc = jdbc;
    }

    /** 판 선택 결과. {@code srcBaseDt} 가 null 이면 판 기준일이 기록되지 않은 NULL 판 */
    public record Edition(LocalDate srcBaseDt) {
        String where() {
            return srcBaseDt == null ? "src_base_dt IS NULL" : "src_base_dt = ?";
        }

        List<Object> params() {
            List<Object> p = new ArrayList<>();
            if (srcBaseDt != null) {
                p.add(srcBaseDt);
            }
            return p;
        }
    }

    /** 요청 기준일 → 판. 기준일이 없으면 최신 판 날짜를 구한다 */
    public Edition resolveEdition(LocalDate baseDt) {
        if (baseDt != null) {
            return new Edition(baseDt);
        }
        Optional<LocalDate> latest = jdbc.one("SELECT MAX(src_base_dt) AS d FROM " + TABLE, List.of(),
                (rs, n) -> JdbcReadSupport.date(rs, "d"));
        return new Edition(latest.orElse(null));
    }

    /**
     * 판 내용이 바뀌었는지 알아보는 표지 (행 수 · 최대 id · 최근 적재 시각).
     * 같은 기준일의 판을 수집기가 다시 적재하면 값이 달라져 캐시를 새로 만든다.
     */
    public String fingerprint(Edition edition) {
        return jdbc.one("SELECT COUNT(*) AS n, COALESCE(MAX(id), 0) AS mx, "
                        + "MAX(COALESCE(updated_at, created_at)) AS ts FROM " + TABLE + " WHERE " + edition.where(),
                edition.params(),
                (rs, n) -> rs.getLong("n") + "|" + rs.getLong("mx") + "|" + rs.getString("ts"))
                .orElse("0");
    }

    /** 판 하나의 (희망지역, 장애유형, 중증여부, 나이)별 인원 */
    public List<SourceRow> groupedRows(Edition edition) {
        String sql = "SELECT region, disability_type, severity, age, COUNT(*) AS n FROM " + TABLE
                + " WHERE " + edition.where() + " GROUP BY region, disability_type, severity, age";
        return jdbc.list(sql, edition.params(), (rs, n) -> new SourceRow(
                rs.getString("region"),
                rs.getString("disability_type"),
                rs.getString("severity"),
                rs.getInt("age"),
                rs.getLong("n")));
    }
}
