package com.company.hypertension.dict.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.company.hypertension.dict.dto.AllBizDictResponse;
import com.company.hypertension.dict.dto.DictOption;
import com.company.hypertension.dict.dto.ModuleDictResponse;
import com.company.hypertension.dict.entity.SysBizDictItem;
import com.company.hypertension.dict.entity.SysBizDictType;
import com.company.hypertension.dict.mapper.SysBizDictItemMapper;
import com.company.hypertension.dict.mapper.SysBizDictTypeMapper;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class BizDictService {

    private static final Set<String> SELECT_DICT_KEYS = Set.of(
            "genderList", "nationList", "durationList", "onMedicationList", "medToleranceList",
            "smokingList", "drinkingList", "exerciseList", "saltList", "rhythmList",
            "uproteinList", "uglucoseList", "uoccultList", "todFundusList", "bpSourceList"
    );

    private static final List<String> MODULES = List.of(
            "common", "preliminaryDiagnosis", "cardiovascularRisk", "objectivesAndMedication"
    );

    private final SysBizDictTypeMapper dictTypeMapper;
    private final SysBizDictItemMapper dictItemMapper;

    public BizDictService(SysBizDictTypeMapper dictTypeMapper, SysBizDictItemMapper dictItemMapper) {
        this.dictTypeMapper = dictTypeMapper;
        this.dictItemMapper = dictItemMapper;
    }

    public AllBizDictResponse getAllBizDict() {
        List<SysBizDictType> types = dictTypeMapper.selectList(new LambdaQueryWrapper<SysBizDictType>()
                .eq(SysBizDictType::getStatus, 1)
                .orderByAsc(SysBizDictType::getId));
        List<SysBizDictItem> items = dictItemMapper.selectList(new LambdaQueryWrapper<SysBizDictItem>()
                .eq(SysBizDictItem::getStatus, 1)
                .orderByAsc(SysBizDictItem::getDictKey, SysBizDictItem::getSortOrder, SysBizDictItem::getId));

        Map<String, List<SysBizDictItem>> itemMap = items.stream()
                .collect(Collectors.groupingBy(SysBizDictItem::getDictKey, LinkedHashMap::new, Collectors.toList()));

        AllBizDictResponse response = new AllBizDictResponse();
        String version = types.stream().map(SysBizDictType::getVersion).filter(Objects::nonNull).max(String::compareTo).orElse("1");
        response.setVersion(version);

        Map<String, ModuleDictResponse> dictMap = new LinkedHashMap<>();
        MODULES.forEach(module -> dictMap.put(module, new ModuleDictResponse()));

        for (SysBizDictType type : types) {
            ModuleDictResponse moduleDict = dictMap.computeIfAbsent(type.getModuleCode(), key -> new ModuleDictResponse());
            List<DictOption> optionList = convertItems(itemMap.getOrDefault(type.getDictKey(), List.of()), type.getDictKey());
            if (SELECT_DICT_KEYS.contains(type.getDictKey())) {
                moduleDict.getSelectDictList().put(type.getDictKey(), optionList);
            } else {
                moduleDict.getCheckBoxList().put(type.getDictKey(), optionList);
            }
        }

        response.setDictMap(dictMap);
        return response;
    }

    private List<DictOption> convertItems(List<SysBizDictItem> items, String dictKey) {
        List<DictOption> result = new ArrayList<>();
        boolean isSelect = SELECT_DICT_KEYS.contains(dictKey);
        for (SysBizDictItem item : items) {
            Object value = parseValue(item.getItemValue());
            if (isSelect) {
                result.add(new DictOption(item.getItemLabel(), null, value));
            } else {
                result.add(new DictOption(null, item.getItemName(), value));
            }
        }
        return result;
    }

    private Object parseValue(String value) {
        if (value == null) {
            return null;
        }
        if (value.matches("^-?\\d+$")) {
            try {
                return Integer.parseInt(value);
            } catch (NumberFormatException ignored) {
                return value;
            }
        }
        return value;
    }
}
