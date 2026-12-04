package com.sweetk.iitp.api.service.emp.jobseeker;

import com.sweetk.iitp.api.service.emp.jobseeker.JobseekerStatCalculator.Cell;
import com.sweetk.iitp.api.service.emp.jobseeker.JobseekerStatCalculator.Mark;
import com.sweetk.iitp.api.service.emp.jobseeker.JobseekerStatCalculator.Result;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 계산기의 판정({@link JobseekerStatCalculator#countDeterminedCells})과 다른 방식으로 만든 시험용 판정기.
 *
 * <p>계산기는 "식 하나·계수 ±1·정수 구간"이라는 성질을 써서 각 가린 칸의 가능한 범위를 구간 덧셈으로 구한다.
 * 이 판정기는 그 성질에 기대지 않는다. 묶음마다 가린 칸 하나를 뺀 나머지 가린 칸들이 만들 수 있는 합을
 * 하나씩 실제로 쌓아 집합으로 만든 뒤(합 집합 동적 계획), 공개 정보와 맞는 그 칸의 값을 모두 센다.
 * 값이 하나뿐이면 확정된 칸이다. 큰 묶음에서도 돌 수 있어 전수 대입이 못 다루는 규모를 대조할 수 있다.</p>
 *
 * <p>'비공개' 칸의 상한은 정할 수 없으므로 {@code cap} 을 쓴다. 상한이 실제 값보다 작으면 결과가 틀리므로
 * 호출하는 쪽이 묶음 인원의 몇 배로 넉넉하게 준다.</p>
 */
final class SumSetOracle {

    private SumSetOracle() {
    }

    /** 결과 표 전체에서 값이 확정되는 가린 칸 수 */
    static int countDetermined(Result r, long cap) {
        Map<String, List<Cell>> as = new LinkedHashMap<>();
        Map<String, List<Cell>> bs = new LinkedHashMap<>();
        for (Cell c : r.tableA()) {
            as.computeIfAbsent(key(c), k -> new ArrayList<>()).add(c);
        }
        for (Cell c : r.tableB()) {
            bs.computeIfAbsent(key(c), k -> new ArrayList<>()).add(c);
        }
        int n = 0;
        for (Map.Entry<String, List<Cell>> e : as.entrySet()) {
            List<Cell> b = bs.get(e.getKey());
            if (b == null || b.isEmpty()) {
                continue;
            }
            n += countDeterminedInGroup(e.getValue(), b, cap);
        }
        return n;
    }

    /** Σ(표 A) = Σ(표 B) 인 한 묶음 */
    static int countDeterminedInGroup(List<Cell> a, List<Cell> b, long cap) {
        long c = 0;                       // Σ(A 가린 칸) − Σ(B 가린 칸) = c
        List<long[]> vars = new ArrayList<>(); // {부호, 하한, 상한}
        for (Cell x : a) {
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
        int determined = 0;
        for (int i = 0; i < vars.size(); i++) {
            // 나머지 가린 칸들이 만들 수 있는 (부호 붙인) 합의 집합을 하나씩 쌓는다
            long curLo = 0;
            long curHi = 0;
            boolean[] cur = {true};      // 처음은 합 0 하나
            for (int j = 0; j < vars.size(); j++) {
                if (j == i) {
                    continue;
                }
                long[] v = vars.get(j);
                long sLo = v[0] > 0 ? v[1] : -v[2];
                long sHi = v[0] > 0 ? v[2] : -v[1];
                long nLo = curLo + sLo;
                long nHi = curHi + sHi;
                boolean[] next = new boolean[(int) (nHi - nLo + 1)];
                // next[t] = cur[t - d] 인 d ∈ [sLo, sHi] 가 하나라도 있으면 참 (누적 합으로 창 안 개수를 센다)
                int[] pre = new int[cur.length + 1];
                for (int k = 0; k < cur.length; k++) {
                    pre[k + 1] = pre[k] + (cur[k] ? 1 : 0);
                }
                for (long t = nLo; t <= nHi; t++) {
                    long from = Math.max(curLo, t - sHi);
                    long to = Math.min(curHi, t - sLo);
                    if (from <= to && pre[(int) (to - curLo + 1)] - pre[(int) (from - curLo)] > 0) {
                        next[(int) (t - nLo)] = true;
                    }
                }
                cur = next;
                curLo = nLo;
                curHi = nHi;
            }
            // sign·x + others = c  →  x = sign·(c − others)
            long[] me = vars.get(i);
            Long only = null;
            boolean many = false;
            for (long o = curLo; o <= curHi && !many; o++) {
                if (!cur[(int) (o - curLo)]) {
                    continue;
                }
                long x = me[0] * (c - o);
                if (x < me[1] || x > me[2]) {
                    continue;
                }
                if (only == null) {
                    only = x;
                } else if (only != x) {
                    many = true;
                }
            }
            if (only != null && !many) {
                determined++;
            }
        }
        return determined;
    }

    private static long[] range(long sign, Mark m, long cap) {
        return m == Mark.LT5 ? new long[]{sign, 1, JobseekerStatCalculator.MIN_DISCLOSED - 1}
                : new long[]{sign, JobseekerStatCalculator.MIN_DISCLOSED, cap};
    }

    private static String key(Cell c) {
        return c.sido() + "|" + c.disabilityType() + "|" + c.severity();
    }
}
