package com.company.hypertension.dict.dto;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class ModuleDictResponse {

    private Map<String, List<DictOption>> selectDictList = new LinkedHashMap<>();
    private Map<String, List<DictOption>> checkBoxList = new LinkedHashMap<>();

    public Map<String, List<DictOption>> getSelectDictList() {
        return selectDictList;
    }

    public void setSelectDictList(Map<String, List<DictOption>> selectDictList) {
        this.selectDictList = selectDictList;
    }

    public Map<String, List<DictOption>> getCheckBoxList() {
        return checkBoxList;
    }

    public void setCheckBoxList(Map<String, List<DictOption>> checkBoxList) {
        this.checkBoxList = checkBoxList;
    }
}
