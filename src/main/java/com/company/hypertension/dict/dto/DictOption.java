package com.company.hypertension.dict.dto;

public class DictOption {

    private String label;
    private String name;
    private Object value;

    public DictOption() {
    }

    public DictOption(String label, String name, Object value) {
        this.label = label;
        this.name = name;
        this.value = value;
    }

    public String getLabel() {
        return label;
    }

    public void setLabel(String label) {
        this.label = label;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Object getValue() {
        return value;
    }

    public void setValue(Object value) {
        this.value = value;
    }
}
