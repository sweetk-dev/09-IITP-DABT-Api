package com.sweetk.iitp.api.service.emp.jobseeker;

import com.sweetk.iitp.api.service.emp.jobseeker.JobseekerStatCalculator.Cell;
import com.sweetk.iitp.api.service.emp.jobseeker.JobseekerStatCalculator.Mark;
import com.sweetk.iitp.api.service.emp.jobseeker.JobseekerStatCalculator.Result;
import com.sweetk.iitp.api.service.emp.jobseeker.JobseekerStatCalculator.SourceRow;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 구직자 집계표 소수 칸 가리기 검증.
 * <p>"값이 확정되는 칸이 없다"는 판정은 계산기 안의 구간 계산과 별개로, 가능한 값을 모두 대입해 보는 방식으로도 확인한다.</p>
 */
class JobseekerStatCalculatorTest {

    private static SourceRow row(String region, String type, String sev, int age, long n) {
        return new SourceRow(region, type, sev, age, n);
    }

    @Test
    void 시도_시군구_연령대_정규화() {
        assertThat(JobseekerStatCalculator.sido("서울특별시 강남구")).isEqualTo("서울");
        assertThat(JobseekerStatCalculator.sido("강원특별자치도 춘천시")).isEqualTo("강원");
        assertThat(JobseekerStatCalculator.sido("전라북도 전주시")).isEqualTo("전북");
        assertThat(JobseekerStatCalculator.sido("전체")).isEqualTo(JobseekerStatCalculator.SIDO_ETC);
        assertThat(JobseekerStatCalculator.sido("전국")).isEqualTo(JobseekerStatCalculator.SIDO_ETC);
        assertThat(JobseekerStatCalculator.sido(null)).isEqualTo(JobseekerStatCalculator.SIDO_ETC);

        assertThat(JobseekerStatCalculator.sigungu("경기도 안양시 만안구")).isEqualTo("안양시");
        assertThat(JobseekerStatCalculator.sigungu("경기도 안양시 동안구")).isEqualTo("안양시");
        assertThat(JobseekerStatCalculator.sigungu("경기도 화성시(수원)")).isEqualTo("화성시");
        assertThat(JobseekerStatCalculator.sigungu("경기도")).isEqualTo(JobseekerStatCalculator.SIGUNGU_UNSPECIFIED);

        assertThat(JobseekerStatCalculator.sidoName("경기도")).isEqualTo("경기");
        assertThat(JobseekerStatCalculator.sidoName(" 서울 ")).isEqualTo("서울");

        assertThat(JobseekerStatCalculator.ageGroup(39)).isEqualTo(30);
        assertThat(JobseekerStatCalculator.ageGroup(40)).isEqualTo(40);
    }

    @Test
    void 일차_억제_1에서_4명은_5미만_0명칸은_없음() {
        List<SourceRow> rows = List.of(
                row("경기도 안양시", "지체장애", "중증", 31, 7),
                row("경기도 수원시", "지체장애", "중증", 33, 2),
                row("경기도 수원시", "지체장애", "중증", 45, 9));
        Result r = JobseekerStatCalculator.calculate(rows);

        for (Cell c : r.tableA()) {
            assertThat(c.ageGroup()).isIn(30, 40); // 0명 연령대는 만들지 않는다
        }
        for (Cell c : concat(r)) {
            if (c.count() < JobseekerStatCalculator.MIN_DISCLOSED) {
                assertThat(c.mark()).isNotEqualTo(Mark.NONE);
            }
            if (c.mark() == Mark.NONE) {
                assertThat(c.disclosedCount()).isEqualTo(c.count());
                assertThat(c.countText()).isEqualTo(Long.toString(c.count()));
            } else {
                assertThat(c.disclosedCount()).isNull();
            }
        }
        assertThat(JobseekerStatCalculator.countDeterminedCells(r)).isZero();
    }

    @Test
    void 한쪽만_가려지면_다른쪽_합으로_역산되므로_칸을_하나_더_가린다() {
        // 표 B: 안양 9, 수원 8 → 묶음 합 17
        // 표 A: 30대 3(가림), 40대 14 → 1차만 하면 30대 = 17 − 14 로 복원된다
        List<SourceRow> rows = List.of(
                row("경기도 안양시", "지체장애", "중증", 31, 3),
                row("경기도 안양시", "지체장애", "중증", 41, 6),
                row("경기도 수원시", "지체장애", "중증", 42, 8));
        Result r = JobseekerStatCalculator.calculate(rows);

        long secondary = concat(r).stream().filter(c -> c.mark() == Mark.SECONDARY).count();
        assertThat(secondary).isGreaterThanOrEqualTo(1);
        // 가장 작은 칸(수원 8)이 추가로 가려진다
        assertThat(r.tableB()).anySatisfy(c -> {
            assertThat(c.sigungu()).isEqualTo("수원시");
            assertThat(c.mark()).isEqualTo(Mark.SECONDARY);
            assertThat(c.countText()).isEqualTo(JobseekerStatCalculator.TEXT_SECONDARY);
        });
        assertThat(JobseekerStatCalculator.countDeterminedCells(r)).isZero();
        assertThat(bruteForceDetermined(r)).isZero();
    }

    @Test
    void 모든_칸이_가려져도_범위로_확정되면_표B_시군구를_합친다() {
        // 표 A: 30대 4 (5 미만) / 표 B: 4개 시 각 1 (5 미만) → 4 = 1+1+1+1 로 모두 확정된다
        List<SourceRow> rows = new ArrayList<>();
        for (String s : List.of("가시", "나시", "다시", "라시")) {
            rows.add(row("서울특별시 " + s, "심장장애", "경증", 33, 1));
        }
        Result r = JobseekerStatCalculator.calculate(rows);

        assertThat(r.mergedGroups()).isEqualTo(1);
        assertThat(r.tableB()).hasSize(1);
        assertThat(r.tableB().get(0).sigungu()).isEqualTo(JobseekerStatCalculator.SIGUNGU_MERGED);
        assertThat(r.tableB().get(0).mark()).isEqualTo(Mark.LT5);
        assertThat(JobseekerStatCalculator.countDeterminedCells(r)).isZero();
        assertThat(bruteForceDetermined(r)).isZero();
    }

    @Test
    void 두_표의_묶음_합은_원천_인원과_같다() {
        Result r = JobseekerStatCalculator.calculate(randomRows(new Random(11), 400));
        long a = r.tableA().stream().mapToLong(Cell::count).sum();
        long b = r.tableB().stream().mapToLong(Cell::count).sum();
        assertThat(a).isEqualTo(b);
    }

    @Test
    void 무작위_자료에서_값이_확정되는_칸이_없다() {
        Random rnd = new Random(20261204);
        for (int t = 0; t < 2000; t++) {
            Result r = JobseekerStatCalculator.calculate(randomRows(rnd, 1 + rnd.nextInt(20)));
            assertThat(JobseekerStatCalculator.countDeterminedCells(r)).isZero();
            int brute = bruteForceDetermined(r);
            if (brute >= 0) {
                assertThat(brute).isZero();
            }
        }
    }

    @Test
    void 판정기와_전수대입_결과가_같다() {
        // 2차 억제를 하지 않은 표에서도 판정기(구간 계산)와 전수 대입이 같은 수를 세는지 확인
        Random rnd = new Random(7);
        int compared = 0;
        for (int t = 0; t < 2000; t++) {
            List<Cell> a = new ArrayList<>();
            List<Cell> b = new ArrayList<>();
            int na = 1 + rnd.nextInt(3);
            int nb = 1 + rnd.nextInt(3);
            long total = 0;
            for (int i = 0; i < na; i++) {
                long v = 1 + rnd.nextInt(9);
                total += v;
                a.add(cell(true, i, v, rnd));
            }
            long rest = total;
            for (int i = 0; i < nb && rest > 0; i++) {
                long v = i == nb - 1 ? rest : 1 + rnd.nextInt((int) Math.max(1, Math.min(rest, 9)));
                v = Math.min(v, rest);
                rest -= v;
                b.add(cell(false, i, v, rnd));
            }
            if (rest != 0) {
                continue;
            }
            Result r = new Result(a, b, 0, 0);
            int brute = bruteForceDetermined(r);
            if (brute < 0) {
                continue;
            }
            assertThat(JobseekerStatCalculator.countDeterminedCells(r)).isEqualTo(brute);
            compared++;
        }
        assertThat(compared).isGreaterThan(1000);
    }

    // ------------------------------------------------------------------

    private static Cell cell(boolean tableA, int i, long v, Random rnd) {
        Mark m = v < 5 ? Mark.LT5 : (rnd.nextInt(4) == 0 ? Mark.SECONDARY : Mark.NONE);
        return new Cell("경기", tableA ? null : "시" + i, "지체장애", "중증", tableA ? i * 10 : null, v, m);
    }

    private static List<SourceRow> randomRows(Random rnd, int n) {
        List<SourceRow> rows = new ArrayList<>();
        int ages = 1 + rnd.nextInt(3);
        int cities = 1 + rnd.nextInt(3);
        for (int k = 0; k < n; k++) {
            long w = rnd.nextInt(3) == 0 ? 1 : 1 + rnd.nextInt(6);
            rows.add(row("경기도 시" + rnd.nextInt(cities), "지체장애", rnd.nextBoolean() ? "중증" : "경증",
                    10 * (1 + rnd.nextInt(ages)) + rnd.nextInt(10), w));
        }
        return rows;
    }

    private static List<Cell> concat(Result r) {
        List<Cell> all = new ArrayList<>(r.tableA());
        all.addAll(r.tableB());
        return all;
    }

    /**
     * 묶음마다 가린 칸에 가능한 값을 모두 대입해, 공개 정보와 맞는 값이 하나뿐인 칸을 센다.
     * "5 미만" = 1~4, "비공개" = 5~max(40, 표에서 가장 큰 실제 인원). 상한이 실제 값보다 작으면 실제 배치가 빠지고, 너무 작으면 상한 때문에 값이 좁혀진다.
     * 대입할 경우의 수가 너무 많은 묶음이 있으면 -1 (전수 대입 생략).
     */
    private static int bruteForceDetermined(Result r) {
        Map<String, List<Cell>> as = new LinkedHashMap<>();
        Map<String, List<Cell>> bs = new LinkedHashMap<>();
        for (Cell c : r.tableA()) {
            as.computeIfAbsent(key(c), k -> new ArrayList<>()).add(c);
        }
        for (Cell c : r.tableB()) {
            bs.computeIfAbsent(key(c), k -> new ArrayList<>()).add(c);
        }
        long cap = Math.max(40, concat(r).stream().mapToLong(Cell::count).max().orElse(0));
        int determined = 0;
        for (Map.Entry<String, List<Cell>> e : as.entrySet()) {
            List<Cell> b = bs.getOrDefault(e.getKey(), List.of());
            if (b.isEmpty()) {
                continue;
            }
            List<long[]> vars = new ArrayList<>();
            long c = 0;
            for (Cell x : e.getValue()) {
                if (x.mark() == Mark.NONE) {
                    c -= x.count();
                } else {
                    vars.add(range(1, x.mark(), cap));
                }
            }
            for (Cell x : b) {
                if (x.mark() == Mark.NONE) {
                    c += x.count();
                } else {
                    vars.add(range(-1, x.mark(), cap));
                }
            }
            if (vars.isEmpty()) {
                continue;
            }
            double combos = 1;
            for (long[] v : vars) {
                combos *= (v[2] - v[1] + 1);
            }
            if (combos > 2_000_000) {
                return -1;
            }
            List<Set<Long>> seen = new ArrayList<>();
            for (int i = 0; i < vars.size(); i++) {
                seen.add(new HashSet<>());
            }
            enumerate(0, vars, new long[vars.size()], c, seen);
            for (Set<Long> s : seen) {
                if (s.size() == 1) {
                    determined++;
                }
            }
        }
        return determined;
    }

    private static long[] range(long sign, Mark m, long cap) {
        return m == Mark.LT5 ? new long[]{sign, 1, 4} : new long[]{sign, 5, cap};
    }

    private static void enumerate(int i, List<long[]> vars, long[] cur, long c, List<Set<Long>> seen) {
        if (i == vars.size()) {
            long s = 0;
            for (int k = 0; k < cur.length; k++) {
                s += vars.get(k)[0] * cur[k];
            }
            if (s == c) {
                for (int k = 0; k < cur.length; k++) {
                    seen.get(k).add(cur[k]);
                }
            }
            return;
        }
        for (long v = vars.get(i)[1]; v <= vars.get(i)[2]; v++) {
            cur[i] = v;
            enumerate(i + 1, vars, cur, c, seen);
        }
    }

    private static String key(Cell c) {
        return c.sido() + "|" + c.disabilityType() + "|" + c.severity();
    }
}
