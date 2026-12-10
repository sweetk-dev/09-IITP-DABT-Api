package com.sweetk.iitp.api.util;

import com.sweetk.iitp.api.exception.BusinessException;
import com.sweetk.iitp.api.exception.ErrorCode;

/**
 * 통계 조회 연도 파라미터(from·to)의 기본 범위 검사.
 * <p>서비스에서 자료 보유 기간과 최대 조회 기간을 다시 확인하지만, 연도 계산(to - from 등)에 들어가기 전에
 * 정수 범위를 벗어난 값을 먼저 걸러 낸다. null 과 0 은 "지정 안 함"으로 보고 통과시킨다.
 */
public final class StatYearParam {

    public static final int MIN_YEAR = 1900;
    public static final int MAX_YEAR = 2100;

    private StatYearParam() {
    }

    public static void check(Integer from, Integer to) {
        checkOne("from", from);
        checkOne("to", to);
    }

    private static void checkOne(String name, Integer year) {
        if (year == null || year == 0) {
            return;
        }
        if (year < MIN_YEAR || year > MAX_YEAR) {
            throw new BusinessException(ErrorCode.INVALID_PARAMETER,
                    String.format("%s(%d) is invalid (allowed year range is %d ~ %d)", name, year, MIN_YEAR, MAX_YEAR));
        }
    }
}
