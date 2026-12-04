package com.sweetk.iitp.api.docs;

import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.AnnotatedBeanDefinition;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.core.type.filter.RegexPatternTypeFilter;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * API 문서의 예시값이 그 입력의 규칙을 지키는지 — 문서 예시값으로 부르면 바로 동작해야 한다.
 *
 * <p>요청 DTO 의 {@code @Schema(example)} 와 컨트롤러 인자의 {@code @Parameter(example)} 를 모두 모아
 * 같은 칸·인자에 붙은 {@code @Pattern}·{@code @Size}·허용값, 그리고 코드 형식 규칙(시도 7자리·시군구 10자리)에 맞는지 본다.
 * 예시값이 실제 자료에 있는지는 서버 시험(문서 예시값으로 전 경로 호출)에서 확인한다.</p>
 */
class ApiDocExampleTest {

    /** 인자·칸 이름으로 정한 코드 형식 (자료의 행정 코드 자리 수) */
    private static final Map<String, String> NAME_RULES = Map.of(
            "sidoCode", "^\\d{7}$",
            "sigunguCode", "^\\d{10}$");

    private static List<Class<?>> scan(String pkg) throws Exception {
        ClassPathScanningCandidateComponentProvider p = new ClassPathScanningCandidateComponentProvider(false) {
            @Override
            protected boolean isCandidateComponent(AnnotatedBeanDefinition beanDefinition) {
                return true;
            }
        };
        p.addIncludeFilter(new RegexPatternTypeFilter(java.util.regex.Pattern.compile(".*")));
        List<Class<?>> out = new ArrayList<>();
        for (var bd : p.findCandidateComponents(pkg)) {
            out.add(Class.forName(bd.getBeanClassName()));
        }
        return out;
    }

    @Test
    void 요청_DTO_예시값이_입력_규칙을_지킨다() throws Exception {
        List<String> bad = new ArrayList<>();
        int checked = 0;
        for (Class<?> c : scan("com.sweetk.iitp.api.dto")) {
            for (Field f : c.getDeclaredFields()) {
                Schema s = f.getAnnotation(Schema.class);
                if (s == null || s.example().isEmpty()) {
                    continue;
                }
                checked++;
                check(c.getSimpleName() + "." + f.getName(), f.getName(), s.example(),
                        f.getAnnotation(Pattern.class), f.getAnnotation(Size.class), s.allowableValues(), bad);
            }
        }
        assertThat(checked).isGreaterThan(20);
        assertThat(bad).as("규칙에 어긋나는 예시값").isEmpty();
    }

    @Test
    void 컨트롤러_인자_예시값이_입력_규칙을_지킨다() throws Exception {
        List<String> bad = new ArrayList<>();
        int checked = 0;
        for (Class<?> c : scan("com.sweetk.iitp.api.controller")) {
            for (Method m : c.getDeclaredMethods()) {
                for (java.lang.reflect.Parameter p : m.getParameters()) {
                    Parameter doc = p.getAnnotation(Parameter.class);
                    if (doc == null || doc.example().isEmpty()) {
                        continue;
                    }
                    checked++;
                    String name = p.getName();
                    PathVariable pv = p.getAnnotation(PathVariable.class);
                    RequestParam rp = p.getAnnotation(RequestParam.class);
                    if (pv != null && !pv.value().isEmpty()) {
                        name = pv.value();
                    } else if (rp != null && !rp.value().isEmpty()) {
                        name = rp.value();
                    }
                    check(c.getSimpleName() + "#" + m.getName() + "(" + name + ")", name, doc.example(),
                            p.getAnnotation(Pattern.class), p.getAnnotation(Size.class), doc.schema().allowableValues(), bad);
                }
            }
        }
        assertThat(checked).isGreaterThan(10);
        assertThat(bad).as("규칙에 어긋나는 예시값").isEmpty();
    }

    private static void check(String where, String name, String example, Pattern pattern, Size size,
                              String[] allowable, List<String> bad) {
        if (pattern != null && !example.matches(pattern.regexp())) {
            bad.add(where + " 예시 '" + example + "' 가 @Pattern " + pattern.regexp() + " 에 맞지 않음");
        }
        if (size != null && (example.length() < size.min() || example.length() > size.max())) {
            bad.add(where + " 예시 '" + example + "' 길이가 @Size(" + size.min() + "~" + size.max() + ") 밖");
        }
        if (allowable != null && allowable.length > 0 && !Arrays.asList(allowable).contains(example)) {
            bad.add(where + " 예시 '" + example + "' 가 허용값 " + Arrays.toString(allowable) + " 에 없음");
        }
        String rule = NAME_RULES.get(name);
        if (rule != null && !example.matches(rule)) {
            bad.add(where + " 예시 '" + example + "' 가 코드 형식 " + rule + " 에 맞지 않음");
        }
    }
}
