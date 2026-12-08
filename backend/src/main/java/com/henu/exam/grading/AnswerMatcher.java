package com.henu.exam.grading;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

import com.henu.exam.question.QuestionType;

/**
 * 客观题判分规则（设计文档 6.2 / 6.3）。
 *
 * 多选：half（少选给一半，错选不得分，默认）/ strict（全对才得分）/ proportion（按比例）
 * 填空：多候选用 | 分隔；支持 NUM:3.14:0.01 数值容差、RE:正则
 */
public final class AnswerMatcher {

    private AnswerMatcher() {
    }

    public static BigDecimal match(QuestionType type, BigDecimal fullScore,
                                   List<String> key, List<String> answer, String multiMode) {
        if (fullScore == null || fullScore.signum() <= 0) {
            return BigDecimal.ZERO;
        }
        if (key == null || key.isEmpty() || answer == null || answer.isEmpty()) {
            return BigDecimal.ZERO;
        }
        return switch (type) {
            case SINGLE -> single(fullScore, key, answer);
            case JUDGE -> judge(fullScore, key, answer);
            case MULTIPLE -> multiple(fullScore, key, answer, multiMode);
            case FILL -> fill(fullScore, key, answer);
            default -> BigDecimal.ZERO;
        };
    }

    private static BigDecimal single(BigDecimal full, List<String> key, List<String> answer) {
        return key.get(0).equalsIgnoreCase(answer.get(0)) ? full : BigDecimal.ZERO;
    }

    private static BigDecimal judge(BigDecimal full, List<String> key, List<String> answer) {
        String k = String.valueOf(key.get(0)).trim().toLowerCase();
        String a = String.valueOf(answer.get(0)).trim().toLowerCase();
        return k.equals(a) ? full : BigDecimal.ZERO;
    }

    private static BigDecimal multiple(BigDecimal full, List<String> key, List<String> answer,
                                       String mode) {
        Set<String> k = new LinkedHashSet<>(key);
        Set<String> a = new LinkedHashSet<>(answer);
        a.removeIf(v -> v == null || v.isBlank());

        boolean noWrong = k.containsAll(a);
        if (a.equals(k)) {
            return full;
        }
        if (!noWrong) {
            return BigDecimal.ZERO;
        }
        String m = mode == null ? "half" : mode.trim().toLowerCase();
        return switch (m) {
            case "strict" -> BigDecimal.ZERO;
            case "proportion" -> full.multiply(BigDecimal.valueOf(a.size()))
                    .divide(BigDecimal.valueOf(k.size()), 2, java.math.RoundingMode.HALF_UP);
            default -> full.divide(BigDecimal.valueOf(2), 2, java.math.RoundingMode.HALF_UP);
        };
    }

    private static BigDecimal fill(BigDecimal full, List<String> key, List<String> answer) {
        String candidates = String.join("|", key);
        String student = String.join("", answer);
        for (String candidate : candidates.split("\\|")) {
            if (matchOne(candidate.trim(), student)) {
                return full;
            }
        }
        return BigDecimal.ZERO;
    }

    private static boolean matchOne(String candidate, String student) {
        if (candidate.isEmpty()) {
            return false;
        }
        if (candidate.startsWith("NUM:")) {
            String[] parts = candidate.split(":");
            if (parts.length >= 2) {
                try {
                    BigDecimal expected = new BigDecimal(parts[1]);
                    BigDecimal tolerance = parts.length >= 3 ? new BigDecimal(parts[2]) : BigDecimal.ZERO;
                    BigDecimal actual = new BigDecimal(student.trim());
                    return actual.subtract(expected).abs().compareTo(tolerance) <= 0;
                } catch (NumberFormatException e) {
                    return false;
                }
            }
            return false;
        }
        if (candidate.startsWith("RE:")) {
            try {
                return Pattern.compile(candidate.substring(3)).matcher(student.trim()).matches();
            } catch (Exception e) {
                return false;
            }
        }
        return normalize(candidate).equals(normalize(student));
    }

    /** 全角转半角、去空白与尾标点、转小写 */
    public static String normalize(String raw) {
        if (raw == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder(raw.length());
        for (int i = 0; i < raw.length(); i++) {
            char c = raw.charAt(i);
            if (c == 0x3000) {
                c = ' ';
            } else if (c >= 0xFF01 && c <= 0xFF5E) {
                c = (char) (c - 0xFEE0);
            }
            sb.append(c);
        }
        String s = sb.toString().toLowerCase().replaceAll("\\s+", "");
        s = s.replaceAll("[。．.,，;；:：!！?？]+$", "");
        return s;
    }

    public static List<String> emptyIfNull(List<String> list) {
        return list == null ? new ArrayList<>() : list;
    }
}
