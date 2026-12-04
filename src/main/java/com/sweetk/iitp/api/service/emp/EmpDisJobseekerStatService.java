package com.sweetk.iitp.api.service.emp;

import com.sweetk.iitp.api.dto.emp.EmpDisJobseekerAgeStatDto;
import com.sweetk.iitp.api.dto.emp.EmpDisJobseekerRegionStatDto;
import com.sweetk.iitp.api.dto.emp.EmpDisJobseekerStatRes;
import com.sweetk.iitp.api.repository.emp.EmpDisJobseekerStatRepository;
import com.sweetk.iitp.api.repository.emp.EmpDisJobseekerStatRepository.Edition;
import com.sweetk.iitp.api.service.emp.jobseeker.JobseekerStatCalculator;
import com.sweetk.iitp.api.service.emp.jobseeker.JobseekerStatCalculator.Cell;
import com.sweetk.iitp.api.service.emp.jobseeker.JobseekerStatCalculator.Result;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;

/**
 * 장애인 구직자 현황 집계 서비스.
 *
 * <p>원천 레코드는 DB 안에서만 쓰고, 공개는 소수 칸을 가린 집계표 2종으로만 한다
 * (규칙은 {@link JobseekerStatCalculator}). 원천 판마다 한 번 계산해 두고, 같은 판이 다시 적재되면 새로 계산한다.</p>
 *
 * <p>필터(시도·장애유형·중증여부)는 가리기를 마친 표에서 행을 고르기만 한다. 필터로 보는 범위가 바뀌어도
 * 가린 칸은 같으므로 필터 조합으로 더 알 수 있는 것은 없다.</p>
 */
@Slf4j
@Service
public class EmpDisJobseekerStatService {

    public static final String DISCLOSURE_RULE =
            "1~4명 칸은 '5 미만', 두 표(연령대·시군구)를 맞춰 계산하면 값이 확정되는 칸은 '비공개'로 표시합니다. "
            + "0명 칸과 합계는 제공하지 않습니다.";

    private final EmpDisJobseekerStatRepository repository;

    /** 판 기준일(없으면 NULL 판) → 계산 결과 */
    private final Map<String, Cached> cache = new ConcurrentHashMap<>();

    private record Cached(String fingerprint, Result result) {
    }

    public EmpDisJobseekerStatService(EmpDisJobseekerStatRepository repository) {
        this.repository = repository;
    }

    /** 표 A — 시도 × 장애유형 × 중증여부 × 연령대 */
    public EmpDisJobseekerStatRes<EmpDisJobseekerAgeStatDto> getAgeTable(
            LocalDate baseDt, String sido, String disabilityType, String severity) {
        Edition edition = repository.resolveEdition(baseDt);
        Result r = result(edition);
        List<EmpDisJobseekerAgeStatDto> items = r.tableA().stream()
                .filter(filter(sido, disabilityType, severity))
                .map(c -> EmpDisJobseekerAgeStatDto.builder()
                        .sido(c.sido())
                        .disabilityType(c.disabilityType())
                        .severity(c.severity())
                        .ageGroup(ageLabel(c.ageGroup()))
                        .count(c.disclosedCount())
                        .countText(c.countText())
                        .build())
                .toList();
        return new EmpDisJobseekerStatRes<>(edition.srcBaseDt(), DISCLOSURE_RULE, items);
    }

    /** 표 B — 시도 × 시군구 × 장애유형 × 중증여부 */
    public EmpDisJobseekerStatRes<EmpDisJobseekerRegionStatDto> getRegionTable(
            LocalDate baseDt, String sido, String disabilityType, String severity) {
        Edition edition = repository.resolveEdition(baseDt);
        Result r = result(edition);
        List<EmpDisJobseekerRegionStatDto> items = r.tableB().stream()
                .filter(filter(sido, disabilityType, severity))
                .map(c -> EmpDisJobseekerRegionStatDto.builder()
                        .sido(c.sido())
                        .sigungu(c.sigungu())
                        .disabilityType(c.disabilityType())
                        .severity(c.severity())
                        .count(c.disclosedCount())
                        .countText(c.countText())
                        .build())
                .toList();
        return new EmpDisJobseekerStatRes<>(edition.srcBaseDt(), DISCLOSURE_RULE, items);
    }

    /** 판 하나의 계산 결과 (판 내용이 바뀌지 않았으면 이전 계산을 다시 쓴다) */
    Result result(Edition edition) {
        String key = String.valueOf(edition.srcBaseDt());
        String fp = repository.fingerprint(edition);
        Cached c = cache.get(key);
        if (c != null && c.fingerprint().equals(fp)) {
            return c.result();
        }
        Result r = JobseekerStatCalculator.calculate(repository.groupedRows(edition));
        int determined = JobseekerStatCalculator.countDeterminedCells(r);
        if (determined != 0) {
            // calculate() 가 이미 0 을 보장한다. 규칙이 깨진 결과는 공개하지 않는다.
            throw new IllegalStateException("집계표 공개 점검 실패: 값이 확정되는 칸 " + determined);
        }
        log.info("[jobseeker-stat] edition={} persons={} cellsA={} cellsB={} mergedGroups={} omittedGroups={}",
                key, r.totalPersons(), r.tableA().size(), r.tableB().size(), r.mergedGroups(), r.omittedGroups());
        if (!r.unmappedRegionTokens().isEmpty()) {
            // 시도 목록에 없는 표기는 '전국·기타'로 들어간다. 원천 표기가 바뀐 것이므로 목록 보강이 필요하다
            log.warn("[jobseeker-stat] edition={} 시도 목록에 없는 희망지역 표기 {}", key, r.unmappedRegionTokens());
        }
        cache.put(key, new Cached(fp, r));
        return r;
    }

    private static Predicate<Cell> filter(String sido, String disabilityType, String severity) {
        String sd = JobseekerStatCalculator.sidoName(sido);
        return c -> matches(sd, c.sido()) && matches(disabilityType, c.disabilityType()) && matches(severity, c.severity());
    }

    private static boolean matches(String want, String actual) {
        return want == null || want.isBlank() || want.trim().equals(actual);
    }

    static String ageLabel(Integer start) {
        if (start == null) {
            return null;
        }
        return start == 0 ? "10세 미만" : start + "대";
    }
}
