package com.sweetk.iitp.api.service.emp;

import com.sweetk.iitp.api.dto.emp.EmpDisJobseekerAgeStatDto;
import com.sweetk.iitp.api.dto.emp.EmpDisJobseekerRegionStatDto;
import com.sweetk.iitp.api.dto.emp.EmpDisJobseekerStatRes;
import com.sweetk.iitp.api.repository.emp.EmpDisJobseekerStatRepository;
import com.sweetk.iitp.api.service.emp.jobseeker.JobseekerStatCalculator.SourceRow;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.assertj.core.api.Assertions.assertThat;

/** 집계 서비스 — 필터·판 선택·캐시 (DB 대신 고정 자료를 돌려주는 저장소로 시험) */
class EmpDisJobseekerStatServiceTest {

    /** DB 없이 고정 자료를 돌려주고, 묶음 조회 횟수를 센다 */
    static class FakeRepository extends EmpDisJobseekerStatRepository {
        List<SourceRow> rows;
        String fingerprint = "v1";
        int groupedCalls;
        LocalDate latest = LocalDate.of(2025, 12, 31);

        FakeRepository(List<SourceRow> rows) {
            super(null);
            this.rows = rows;
        }

        @Override
        public Edition resolveEdition(LocalDate baseDt) {
            return new Edition(baseDt != null ? baseDt : latest);
        }

        @Override
        public String fingerprint(Edition edition) {
            return fingerprint;
        }

        @Override
        public List<SourceRow> groupedRows(Edition edition) {
            groupedCalls++;
            return edition.srcBaseDt().equals(latest) ? rows : List.of();
        }
    }

    private static List<SourceRow> sample() {
        Random rnd = new Random(5);
        String[] regions = {"서울특별시 강남구", "서울 송파구", "경기도 안양시 만안구", "경기 안양시 동안구", "경기도 수원시 권선구",
                "부산광역시 해운대구", "전체", "경기 화성시(수원)"};
        String[] types = {"지체장애", "시각장애", "청각장애", "지적장애"};
        String[] sevs = {"중증", "경증"};
        List<SourceRow> rows = new ArrayList<>();
        for (int i = 0; i < 1500; i++) {
            rows.add(new SourceRow(regions[rnd.nextInt(regions.length)], types[rnd.nextInt(types.length)],
                    sevs[rnd.nextInt(2)], 18 + rnd.nextInt(60), 1));
        }
        return rows;
    }

    @Test
    void 필터는_행을_고르기만_하고_가린_칸은_그대로다() {
        EmpDisJobseekerStatService svc = new EmpDisJobseekerStatService(new FakeRepository(sample()));
        EmpDisJobseekerStatRes<EmpDisJobseekerRegionStatDto> all = svc.getRegionTable(null, null, null, null);

        for (String sido : List.of("서울", "경기", "부산", "전국·기타")) {
            for (String sev : List.of("중증", "경증")) {
                var part = svc.getRegionTable(null, sido, null, sev).getItems();
                var expected = all.getItems().stream()
                        .filter(x -> x.getSido().equals(sido) && x.getSeverity().equals(sev)).toList();
                assertThat(part).usingRecursiveFieldByFieldElementComparator().containsExactlyElementsOf(expected);
            }
        }
    }

    @Test
    void 시도는_정식_이름으로_걸러도_약칭과_같다() {
        EmpDisJobseekerStatService svc = new EmpDisJobseekerStatService(new FakeRepository(sample()));
        var full = svc.getAgeTable(null, "경기도", null, null).getItems();
        var shortName = svc.getAgeTable(null, "경기", null, null).getItems();
        assertThat(full).isNotEmpty();
        assertThat(full).usingRecursiveFieldByFieldElementComparator().containsExactlyElementsOf(shortName);
    }

    @Test
    void 응답에는_합계가_없고_가린_칸은_인원이_비어_있다() {
        EmpDisJobseekerStatService svc = new EmpDisJobseekerStatService(new FakeRepository(sample()));
        EmpDisJobseekerStatRes<EmpDisJobseekerAgeStatDto> res = svc.getAgeTable(null, null, null, null);

        assertThat(res.getSrcBaseDt()).isEqualTo(LocalDate.of(2025, 12, 31));
        assertThat(res.getDisclosureRule()).contains("5 미만").contains("비공개");
        assertThat(res.getItems()).allSatisfy(x -> {
            if (x.getCount() == null) {
                assertThat(x.getCountText()).isIn("5 미만", "비공개");
            } else {
                assertThat(x.getCount()).isGreaterThanOrEqualTo(5);
                assertThat(x.getCountText()).isEqualTo(Long.toString(x.getCount()));
            }
        });
        assertThat(res.getItems()).extracting(EmpDisJobseekerAgeStatDto::getAgeGroup).allMatch(a -> a.endsWith("대") || a.equals("10세 미만"));
    }

    @Test
    void 같은_판은_다시_계산하지_않고_판이_다시_적재되면_새로_계산한다() {
        FakeRepository repo = new FakeRepository(sample());
        EmpDisJobseekerStatService svc = new EmpDisJobseekerStatService(repo);

        svc.getAgeTable(null, null, null, null);
        svc.getRegionTable(null, "경기", null, null);
        svc.getAgeTable(LocalDate.of(2025, 12, 31), null, null, null);
        assertThat(repo.groupedCalls).isEqualTo(1);

        // 수집기가 같은 기준일 판을 다시 적재 — 표지가 바뀌면 새 자료로 다시 계산해야 한다
        repo.rows = new ArrayList<>(repo.rows);
        repo.rows.add(new SourceRow("제주특별자치도 제주시", "지체장애", "중증", 40, 9));
        repo.fingerprint = "v2";
        var after = svc.getRegionTable(null, "제주", null, null).getItems();
        assertThat(repo.groupedCalls).isEqualTo(2);
        assertThat(after).anySatisfy(x -> assertThat(x.getSigungu()).isEqualTo("제주시"));
    }

    @Test
    void 없는_판은_빈_목록과_요청한_기준일을_돌려준다() {
        EmpDisJobseekerStatService svc = new EmpDisJobseekerStatService(new FakeRepository(sample()));
        var res = svc.getAgeTable(LocalDate.of(2023, 12, 31), null, null, null);
        assertThat(res.getSrcBaseDt()).isEqualTo(LocalDate.of(2023, 12, 31));
        assertThat(res.getItems()).isEmpty();
    }

    @Test
    void 연령대_표시() {
        assertThat(EmpDisJobseekerStatService.ageLabel(0)).isEqualTo("10세 미만");
        assertThat(EmpDisJobseekerStatService.ageLabel(30)).isEqualTo("30대");
        assertThat(EmpDisJobseekerStatService.ageLabel(null)).isNull();
    }
}
