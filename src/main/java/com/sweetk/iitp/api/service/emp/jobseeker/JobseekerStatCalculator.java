package com.sweetk.iitp.api.service.emp.jobseeker;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * 장애인 구직자 현황 집계표 2종을 만들고 소수 칸을 가린다.
 *
 * <p><b>공개 표</b></p>
 * <ul>
 *   <li>표 A — 시도 × 장애유형 × 중증여부 × 연령대(10세 단위)</li>
 *   <li>표 B — 시도 × 시군구 × 장애유형 × 중증여부</li>
 * </ul>
 * <p>세부 직종·구직 등록일·희망 임금은 집계 축으로 쓰지 않는다. 표 밖의 합계(시도별 총계 등)는 만들지 않는다 —
 * 합계가 하나 더 공개되면 가린 칸을 빼기로 되살릴 수 있는 경로가 늘어난다.</p>
 *
 * <p><b>1차 억제</b> — 인원 1~4명 칸은 숫자 대신 "5 미만"으로 내보낸다. 0명 칸은 만들지 않는다.</p>
 *
 * <p><b>2차 억제</b> — 두 표는 (시도·장애유형·중증여부) 묶음마다 인원 합이 같다.
 * 그래서 한 묶음 안에서 "표 A 칸들의 합 = 표 B 칸들의 합" 이라는 식 하나가 성립하고,
 * 가린 칸의 값 범위("5 미만" = 1~4, "비공개" = 5 이상)를 함께 쓰면 가린 칸 값이 하나로 정해질 수 있다.
 * 예) 표 A 가린 칸 하나가 나머지 칸이 모두 보이는 표 B 묶음 합에서 바로 나오는 경우,
 *     표 A "5 미만" 1칸 = 표 B "5 미만" 4칸 이면 4 = 1+1+1+1 로 모두 확정되는 경우.
 * 값이 확정되는 칸이 있는 묶음에서만 아직 보이는 칸 중 인원이 가장 적은 칸을 "비공개"로 하나 더 가리고,
 * 확정되는 칸이 없어질 때까지 반복한다.
 * 더 가릴 칸이 없는 묶음은 표 B 의 시군구 칸들을 "기타(통합)" 한 칸으로 합친다.
 * 그래도 남으면 그 묶음의 표 B 칸을 내보내지 않는다.</p>
 *
 * <p>이 클래스는 DB·스프링에 의존하지 않는다. 원천 판 하나의 (희망지역, 장애유형, 중증여부, 나이)별 인원을 받아
 * 결과 표를 돌려준다.</p>
 */
public final class JobseekerStatCalculator {

    /** 이 인원 미만인 칸은 숫자를 내보내지 않는다 */
    public static final int MIN_DISCLOSED = 5;

    public static final String SIDO_ETC = "전국·기타";
    public static final String SIGUNGU_UNSPECIFIED = "시군구 미지정";
    public static final String SIGUNGU_MERGED = "기타(통합)";
    public static final String UNKNOWN = "미상";

    public static final String TEXT_LT5 = "5 미만";
    public static final String TEXT_SECONDARY = "비공개";

    /** 시도 표시 순서 (행정표준코드 순) */
    public static final List<String> SIDO_ORDER = List.of(
            "서울", "부산", "대구", "인천", "광주", "대전", "울산", "세종", "경기",
            "강원", "충북", "충남", "전북", "전남", "경북", "경남", "제주", SIDO_ETC);

    private static final Map<String, String> SIDO_ALIASES = new HashMap<>();

    static {
        alias("서울", "서울특별시", "서울시");
        alias("부산", "부산광역시", "부산시");
        alias("대구", "대구광역시", "대구시");
        alias("인천", "인천광역시", "인천시");
        alias("광주", "광주광역시");
        alias("대전", "대전광역시", "대전시");
        alias("울산", "울산광역시", "울산시");
        alias("세종", "세종특별자치시", "세종시");
        alias("경기", "경기도");
        alias("강원", "강원도", "강원특별자치도");
        alias("충북", "충청북도");
        alias("충남", "충청남도");
        alias("전북", "전라북도", "전북특별자치도");
        alias("전남", "전라남도");
        alias("경북", "경상북도");
        alias("경남", "경상남도");
        alias("제주", "제주도", "제주특별자치도");
        alias(SIDO_ETC, "전체", "전국", "기타");
    }

    private static void alias(String sido, String... names) {
        SIDO_ALIASES.put(sido, sido);
        for (String n : names) {
            SIDO_ALIASES.put(n, sido);
        }
    }

    /** 가림 상태 */
    public enum Mark {
        /** 숫자 공개 */
        NONE,
        /** 1차 억제 — 1~4명 */
        LT5,
        /** 2차 억제 — 5명 이상이지만 다른 칸 복원을 막으려고 가림 */
        SECONDARY
    }

    /** 원천 판 하나의 묶음 인원 (DB 에서 희망지역·장애유형·중증여부·나이로 GROUP BY 한 결과) */
    public record SourceRow(String region, String disabilityType, String severity, int age, long count) {
    }

    /**
     * 결과 칸.
     * @param sigungu  표 B 칸만 값이 있다 (표 A 는 null)
     * @param ageGroup 표 A 칸만 값이 있다 — 연령대 시작 나이(0, 10, 20 …). 표 B 는 null
     * @param count    실제 인원. 공개 여부는 {@link #mark()} 로 판단한다 (응답에는 {@link #disclosedCount()} 를 쓴다)
     */
    public record Cell(String sido, String sigungu, String disabilityType, String severity, Integer ageGroup,
                       long count, Mark mark) {

        /** 공개되는 인원. 가린 칸은 null */
        public Long disclosedCount() {
            return mark == Mark.NONE ? count : null;
        }

        /** 공개 표시 문자열: 숫자 / "5 미만" / "비공개" */
        public String countText() {
            return switch (mark) {
                case NONE -> Long.toString(count);
                case LT5 -> TEXT_LT5;
                case SECONDARY -> TEXT_SECONDARY;
            };
        }
    }

    /**
     * 계산 결과.
     * @param mergedGroups          표 B 시군구 칸을 "기타(통합)"으로 합친 묶음 수
     * @param omittedGroups         표 B 칸을 내보내지 않은 묶음 수
     * @param unmappedRegionTokens  시도 목록에 없어 "전국·기타"로 넣은 희망지역 첫 낱말.
     *                              원천 표기가 바뀌면 여기에 나타나므로 운영 로그로 알린다
     */
    public record Result(List<Cell> tableA, List<Cell> tableB, int mergedGroups, int omittedGroups,
                         Set<String> unmappedRegionTokens) {

        public Result(List<Cell> tableA, List<Cell> tableB, int mergedGroups, int omittedGroups) {
            this(tableA, tableB, mergedGroups, omittedGroups, Set.of());
        }

        public long totalPersons() {
            return tableA.stream().mapToLong(Cell::count).sum();
        }
    }

    private JobseekerStatCalculator() {
    }

    // ------------------------------------------------------------------
    // 정규화
    // ------------------------------------------------------------------

    /** 희망지역 첫 낱말 → 17개 시도 약칭 또는 "전국·기타" */
    public static String sido(String region) {
        String first = token(region, 0);
        if (first == null) {
            return SIDO_ETC;
        }
        return SIDO_ALIASES.getOrDefault(first, SIDO_ETC);
    }

    /** 희망지역 첫 낱말이 시도 목록에 있는지 (비어 있으면 '지역 미지정'으로 보고 목록에 있는 것으로 친다) */
    public static boolean isKnownSido(String region) {
        String first = token(region, 0);
        return first == null || SIDO_ALIASES.containsKey(first);
    }

    /** 조회 조건의 시도 이름 → 표에 쓰는 약칭 ("경기도" → "경기"). 모르는 이름은 그대로 돌려준다 */
    public static String sidoName(String name) {
        if (name == null) {
            return null;
        }
        String n = name.trim();
        return SIDO_ALIASES.getOrDefault(n, n);
    }

    /**
     * 희망지역 두 번째 낱말 → 시군구. 괄호 덧말은 뗀다(예: "화성시(수원)" → "화성시").
     * 구 단위(만안구·동안구)는 세 번째 낱말이라 시 단위로 합쳐진다. 두 번째 낱말이 없거나 "전체"면 "시군구 미지정".
     */
    public static String sigungu(String region) {
        String second = token(region, 1);
        if (second == null) {
            return SIGUNGU_UNSPECIFIED;
        }
        int p = second.indexOf('(');
        if (p > 0) {
            second = second.substring(0, p);
        }
        if (second.isBlank() || second.equals("전체")) {
            return SIGUNGU_UNSPECIFIED;
        }
        return second;
    }

    /** 나이 → 연령대 시작 나이 (10세 단위) */
    public static int ageGroup(int age) {
        return Math.floorDiv(Math.max(0, age), 10) * 10;
    }

    private static String token(String s, int idx) {
        if (s == null) {
            return null;
        }
        String[] parts = s.trim().split("\\s+");
        if (idx >= parts.length || parts[idx].isBlank()) {
            return null;
        }
        return parts[idx];
    }

    private static String nz(String s) {
        return s == null || s.isBlank() ? UNKNOWN : s.trim();
    }

    // ------------------------------------------------------------------
    // 계산
    // ------------------------------------------------------------------

    /** 묶음 키: (시도, 장애유형, 중증여부) */
    private record GroupKey(String sido, String disabilityType, String severity) {
    }

    /** 계산 중에 쓰는 가변 칸 */
    private static final class Work {
        final boolean tableA;
        final String sido;
        final String sigungu;
        final String disabilityType;
        final String severity;
        final Integer ageGroup;
        long count;
        Mark mark = Mark.NONE;

        Work(boolean tableA, String sido, String sigungu, String disabilityType, String severity, Integer ageGroup) {
            this.tableA = tableA;
            this.sido = sido;
            this.sigungu = sigungu;
            this.disabilityType = disabilityType;
            this.severity = severity;
            this.ageGroup = ageGroup;
        }

        String sortKey() {
            return (tableA ? "A|" : "B|") + (sigungu == null ? "" : sigungu) + "|" + (ageGroup == null ? "" : ageGroup);
        }

        Cell toCell() {
            return new Cell(sido, sigungu, disabilityType, severity, ageGroup, count, mark);
        }
    }

    private static final class Group {
        final List<Work> a = new ArrayList<>();
        List<Work> b = new ArrayList<>();
        boolean merged;
        boolean omitted;
    }

    /** 원천 묶음 인원으로 표 A·B 를 만들고 1차·2차 억제를 적용한다 */
    public static Result calculate(Collection<SourceRow> rows) {
        Map<GroupKey, Group> groups = new TreeMap<>(GROUP_ORDER);
        Map<String, Work> aIndex = new HashMap<>();
        Map<String, Work> bIndex = new HashMap<>();

        Set<String> unmapped = new TreeSet<>();
        for (SourceRow r : rows) {
            if (r.count() <= 0) {
                continue;
            }
            if (!isKnownSido(r.region())) {
                unmapped.add(token(r.region(), 0));
            }
            String sd = sido(r.region());
            String sg = sigungu(r.region());
            String dt = nz(r.disabilityType());
            String sv = nz(r.severity());
            int ag = ageGroup(r.age());
            GroupKey gk = new GroupKey(sd, dt, sv);
            Group g = groups.computeIfAbsent(gk, k -> new Group());

            Work wa = aIndex.computeIfAbsent(sd + "|" + dt + "|" + sv + "|" + ag, k -> {
                Work w = new Work(true, sd, null, dt, sv, ag);
                g.a.add(w);
                return w;
            });
            wa.count += r.count();

            Work wb = bIndex.computeIfAbsent(sd + "|" + sg + "|" + dt + "|" + sv, k -> {
                Work w = new Work(false, sd, sg, dt, sv, null);
                g.b.add(w);
                return w;
            });
            wb.count += r.count();
        }

        // 1차 억제
        for (Group g : groups.values()) {
            g.a.forEach(JobseekerStatCalculator::primary);
            g.b.forEach(JobseekerStatCalculator::primary);
        }

        // 2차 억제 — 묶음 하나의 조치는 다른 묶음에 영향이 없으므로 묶음마다 끝날 때까지 반복한다
        int merged = 0;
        int omitted = 0;
        for (Group g : groups.values()) {
            int guard = g.a.size() + g.b.size() + 3;
            while (hasDeterminedCell(g) && guard-- > 0) {
                Work next = smallestVisible(g);
                if (next != null) {
                    next.mark = Mark.SECONDARY;
                } else if (!g.merged && g.b.size() > 1) {
                    Work first = g.b.get(0);
                    Work m = new Work(false, first.sido, SIGUNGU_MERGED, first.disabilityType, first.severity, null);
                    m.count = g.b.stream().mapToLong(w -> w.count).sum();
                    primary(m);
                    g.b = new ArrayList<>(List.of(m));
                    g.merged = true;
                    merged++;
                } else {
                    g.b = new ArrayList<>();
                    g.omitted = true;
                    omitted++;
                }
            }
            if (hasDeterminedCell(g)) {
                // 위 반복은 묶음의 칸 수 안에서 반드시 끝난다. 여기 오면 계산 규칙이 깨진 것이다.
                throw new IllegalStateException("2차 억제가 끝나지 않은 묶음이 있습니다");
            }
        }

        List<Cell> tableA = new ArrayList<>();
        List<Cell> tableB = new ArrayList<>();
        for (Group g : groups.values()) {
            g.a.stream().sorted(Comparator.comparing(w -> w.ageGroup)).forEach(w -> tableA.add(w.toCell()));
            g.b.stream().sorted(Comparator.comparing(w -> w.sigungu)).forEach(w -> tableB.add(w.toCell()));
        }
        tableB.sort(Comparator.comparingInt((Cell c) -> sidoRank(c.sido()))
                .thenComparing(Cell::sigungu)
                .thenComparing(Cell::disabilityType)
                .thenComparing(Cell::severity));
        return new Result(List.copyOf(tableA), List.copyOf(tableB), merged, omitted, Set.copyOf(unmapped));
    }

    private static void primary(Work w) {
        w.mark = w.count < MIN_DISCLOSED ? Mark.LT5 : Mark.NONE;
    }

    /** 묶음 안에서 아직 보이는 칸 중 인원이 가장 적은 칸 (같으면 표 A, 그다음 이름순) */
    private static Work smallestVisible(Group g) {
        Work best = null;
        List<Work> all = new ArrayList<>(g.a);
        all.addAll(g.b);
        for (Work w : all) {
            if (w.mark != Mark.NONE) {
                continue;
            }
            if (best == null || w.count < best.count
                    || (w.count == best.count && w.sortKey().compareTo(best.sortKey()) < 0)) {
                best = w;
            }
        }
        return best;
    }

    // ------------------------------------------------------------------
    // 복원 판정
    // ------------------------------------------------------------------

    /** 사실상 상한 없음 (인원 합보다 충분히 크고, 더해도 넘치지 않는 값) */
    private static final long INF = 1_000_000_000_000L;

    private static long lower(Mark m) {
        return m == Mark.LT5 ? 1 : MIN_DISCLOSED;
    }

    private static long upper(Mark m) {
        return m == Mark.LT5 ? MIN_DISCLOSED - 1 : INF;
    }

    private static boolean hasDeterminedCell(Group g) {
        if (g.omitted) {
            return false;
        }
        return determinedCount(g.a, g.b) > 0;
    }

    /**
     * 한 묶음에서 공개 정보만으로 값이 하나로 정해지는 가린 칸의 수.
     *
     * <p>공개 정보: 보이는 칸의 숫자, 가린 칸의 범위(LT5 = 1~4, SECONDARY = 5 이상), 그리고 식
     * Σ(표 A 가린 칸) − Σ(표 B 가린 칸) = Σ(표 B 보이는 칸) − Σ(표 A 보이는 칸).
     * 식이 하나이고 계수가 ±1, 범위가 정수 구간이므로, 각 가린 칸이 가질 수 있는 값은
     * 다른 가린 칸들의 범위로 계산한 정수 구간과 같다. 그 구간이 한 점이면 값이 확정된 것이다.</p>
     *
     * @param a 묶음의 표 A 칸
     * @param b 묶음의 표 B 칸 (빈 목록이면 식이 없으므로 확정되는 칸도 없다)
     */
    static int determinedCount(List<Work> a, List<Work> b) {
        if (a.isEmpty() || b.isEmpty()) {
            return 0;
        }
        long c = 0;
        List<long[]> vars = new ArrayList<>(); // {부호, 하한, 상한}
        for (Work w : a) {
            if (w.mark == Mark.NONE) {
                c -= w.count;
            } else {
                vars.add(new long[]{1, lower(w.mark), upper(w.mark)});
            }
        }
        for (Work w : b) {
            if (w.mark == Mark.NONE) {
                c += w.count;
            } else {
                vars.add(new long[]{-1, lower(w.mark), upper(w.mark)});
            }
        }
        if (vars.isEmpty()) {
            return 0;
        }
        // 전체 항의 합 범위 (부호 반영)
        long sumLo = 0;
        long sumHi = 0;
        for (long[] v : vars) {
            if (v[0] > 0) {
                sumLo += v[1];
                sumHi += v[2];
            } else {
                sumLo -= v[2];
                sumHi -= v[1];
            }
        }
        int determined = 0;
        for (long[] v : vars) {
            long sign = v[0];
            long myLo = sign > 0 ? v[1] : -v[2];
            long myHi = sign > 0 ? v[2] : -v[1];
            long otherLo = sumLo - myLo;
            long otherHi = sumHi - myHi;
            // sign·x = c − others
            long termLo = c - otherHi;
            long termHi = c - otherLo;
            long xLo = sign > 0 ? termLo : -termHi;
            long xHi = sign > 0 ? termHi : -termLo;
            xLo = Math.max(xLo, v[1]);
            xHi = Math.min(xHi, v[2]);
            if (xLo == xHi) {
                determined++;
            }
        }
        return determined;
    }

    /**
     * 결과 표 전체에서 값이 확정되는 가린 칸 수. 결과를 공개해도 되는지 확인하는 용도(테스트·운영 점검).
     * 표 A·B 를 묶음별로 다시 맞춰 {@link #determinedCount} 로 센다.
     */
    public static int countDeterminedCells(Result r) {
        Map<GroupKey, List<Work>> as = new LinkedHashMap<>();
        Map<GroupKey, List<Work>> bs = new LinkedHashMap<>();
        for (Cell c : r.tableA()) {
            as.computeIfAbsent(new GroupKey(c.sido(), c.disabilityType(), c.severity()), k -> new ArrayList<>())
                    .add(fromCell(true, c));
        }
        for (Cell c : r.tableB()) {
            bs.computeIfAbsent(new GroupKey(c.sido(), c.disabilityType(), c.severity()), k -> new ArrayList<>())
                    .add(fromCell(false, c));
        }
        int n = 0;
        for (Map.Entry<GroupKey, List<Work>> e : as.entrySet()) {
            n += determinedCount(e.getValue(), bs.getOrDefault(e.getKey(), List.of()));
        }
        return n;
    }

    private static Work fromCell(boolean tableA, Cell c) {
        Work w = new Work(tableA, c.sido(), c.sigungu(), c.disabilityType(), c.severity(), c.ageGroup());
        w.count = c.count();
        w.mark = c.mark();
        return w;
    }

    // ------------------------------------------------------------------
    // 정렬
    // ------------------------------------------------------------------

    public static int sidoRank(String sido) {
        int i = SIDO_ORDER.indexOf(sido);
        return i < 0 ? SIDO_ORDER.size() : i;
    }

    private static final Comparator<GroupKey> GROUP_ORDER = Comparator
            .comparingInt((GroupKey k) -> sidoRank(k.sido()))
            .thenComparing(GroupKey::disabilityType)
            .thenComparing(GroupKey::severity);
}
