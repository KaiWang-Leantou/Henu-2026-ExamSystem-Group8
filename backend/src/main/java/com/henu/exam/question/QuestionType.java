package com.henu.exam.question;

public enum QuestionType {

    SINGLE(true),
    MULTIPLE(true),
    JUDGE(true),
    FILL(true),
    SHORT(false),
    ESSAY(false);

    private final boolean objective;

    QuestionType(boolean objective) {
        this.objective = objective;
    }

    /** 客观题可自动判分 */
    public boolean isObjective() {
        return objective;
    }

    public static QuestionType of(String value) {
        if (value == null) {
            return null;
        }
        for (QuestionType t : values()) {
            if (t.name().equalsIgnoreCase(value.trim())) {
                return t;
            }
        }
        return null;
    }
}
