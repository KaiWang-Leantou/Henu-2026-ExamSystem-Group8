package com.henu.exam.admin.dto;

public class ConfigItem {

    private String key;
    private String value;
    private String label;
    private String type;
    private String options;

    public ConfigItem() {
    }

    public ConfigItem(String key, String value, String label, String type, String options) {
        this.key = key;
        this.value = value;
        this.label = label;
        this.type = type;
        this.options = options;
    }

    public String getKey() {
        return key;
    }

    public String getValue() {
        return value;
    }

    public String getLabel() {
        return label;
    }

    public String getType() {
        return type;
    }

    public String getOptions() {
        return options;
    }
}
