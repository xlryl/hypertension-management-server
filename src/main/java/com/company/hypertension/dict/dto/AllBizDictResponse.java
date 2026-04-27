package com.company.hypertension.dict.dto;

import java.util.LinkedHashMap;
import java.util.Map;

public class AllBizDictResponse {

    private String version;
    private Map<String, ModuleDictResponse> dictMap = new LinkedHashMap<>();

    public String getVersion() {
        return version;
    }

    public void setVersion(String version) {
        this.version = version;
    }

    public Map<String, ModuleDictResponse> getDictMap() {
        return dictMap;
    }

    public void setDictMap(Map<String, ModuleDictResponse> dictMap) {
        this.dictMap = dictMap;
    }
}
