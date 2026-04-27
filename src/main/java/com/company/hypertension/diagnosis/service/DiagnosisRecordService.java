package com.company.hypertension.diagnosis.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.company.hypertension.common.BusinessException;
import com.company.hypertension.diagnosis.dto.ComprehensiveEvaluationResponse;
import com.company.hypertension.diagnosis.dto.DiagnosisRecordResponse;
import com.company.hypertension.diagnosis.dto.DiagnosisSubmitRequest;
import com.company.hypertension.diagnosis.dto.DiagnosisSubmitResponse;
import com.company.hypertension.diagnosis.entity.DiagnosisRecord;
import com.company.hypertension.diagnosis.mapper.DiagnosisRecordMapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Service
public class DiagnosisRecordService {

    private final DiagnosisRecordMapper diagnosisRecordMapper;
    private final ObjectMapper objectMapper;

    public DiagnosisRecordService(DiagnosisRecordMapper diagnosisRecordMapper, ObjectMapper objectMapper) {
        this.diagnosisRecordMapper = diagnosisRecordMapper;
        this.objectMapper = objectMapper;
    }

    public void saveRecord(DiagnosisSubmitRequest request, DiagnosisSubmitResponse response) {
        String patientId = request == null || request.patientId() == null || request.patientId().isBlank()
                ? "default"
                : request.patientId();
        DiagnosisRecord record = new DiagnosisRecord();
        record.setPatientId(patientId);
        record.setModuleCode(request.moduleCode());
        record.setFormDataJson(writeJson(request.formData() == null ? Map.of() : request.formData()));
        record.setResultJson(writeJson(response));
        record.setCreatedAt(LocalDateTime.now());
        record.setUpdatedAt(LocalDateTime.now());
        int inserted = diagnosisRecordMapper.insert(record);
        if (inserted <= 0) {
            throw new BusinessException(500, "诊断记录保存失败");
        }
    }

    public DiagnosisRecordResponse getLatestRecord(String patientId, String moduleCode) {
        validatePatientId(patientId);
        if (moduleCode == null || moduleCode.isBlank()) {
            throw new BusinessException(400, "缺少模块编码");
        }
        DiagnosisRecord record = diagnosisRecordMapper.selectOne(new LambdaQueryWrapper<DiagnosisRecord>()
                .eq(DiagnosisRecord::getPatientId, patientId)
                .eq(DiagnosisRecord::getModuleCode, moduleCode)
                .orderByDesc(DiagnosisRecord::getCreatedAt)
                .last("limit 1"));
        return toRecordResponse(record);
    }

    public List<DiagnosisRecordResponse> getHistory(String patientId, String moduleCode) {
        validatePatientId(patientId);
        LambdaQueryWrapper<DiagnosisRecord> wrapper = new LambdaQueryWrapper<DiagnosisRecord>()
                .eq(DiagnosisRecord::getPatientId, patientId)
                .orderByDesc(DiagnosisRecord::getCreatedAt);
        if (moduleCode != null && !moduleCode.isBlank()) {
            wrapper.eq(DiagnosisRecord::getModuleCode, moduleCode);
        }
        return diagnosisRecordMapper.selectList(wrapper).stream()
                .map(this::toRecordResponse)
                .toList();
    }

    public ComprehensiveEvaluationResponse buildComprehensiveEvaluation(String patientId) {
        List<DiagnosisRecordResponse> history = getHistory(patientId, null);
        DiagnosisSubmitResponse preliminary = getLatestModuleResult(history, "preliminaryDiagnosis");
        DiagnosisSubmitResponse cardiovascular = getLatestModuleResult(history, "cardiovascularRisk");
        DiagnosisSubmitResponse objectives = getLatestModuleResult(history, "objectivesAndMedication");

        String riskLevel = cardiovascular != null ? cardiovascular.riskLevel() : null;
        String summaryLevel;
        if ("极高危".equals(riskLevel)) {
            summaryLevel = "总体高危 · 建议强化干预与专科随访";
        } else if ("高危".equals(riskLevel)) {
            summaryLevel = "总体偏高危 · 建议规范药物与密切随访";
        } else if ("中危".equals(riskLevel)) {
            summaryLevel = "总体中危 · 建议尽快达标管理";
        } else {
            summaryLevel = "总体可控 · 建议规范随访";
        }

        List<String> summaryParts = new java.util.ArrayList<>();
        if (preliminary != null && preliminary.diagnosisTitle() != null && !preliminary.diagnosisTitle().isBlank()) {
            summaryParts.add("初步诊断提示：" + preliminary.diagnosisTitle());
        }
        if (riskLevel != null && !riskLevel.isBlank()) {
            summaryParts.add("心血管风险分层为" + riskLevel);
        }
        if (objectives != null && objectives.targetValueText() != null && !objectives.targetValueText().isBlank()) {
            summaryParts.add("当前建议降压目标" + objectives.targetValueText());
        }
        String summaryDesc = summaryParts.isEmpty()
                ? "当前暂无完整评估记录，请先完成三个评估模块提交。"
                : String.join("，", summaryParts) + "。";

        String todConclusion = "暂未提示";
        if (preliminary != null && preliminary.todItems() != null) {
            List<String> abnormal = preliminary.todItems().stream()
                    .filter(item -> "abnormal".equals(item.status()))
                    .map(DiagnosisSubmitResponse.TodItem::text)
                    .filter(text -> text != null && !text.isBlank())
                    .toList();
            if (!abnormal.isEmpty()) {
                todConclusion = String.join("、", abnormal);
            }
        }
        if ("暂未提示".equals(todConclusion) && cardiovascular != null && cardiovascular.todItems() != null) {
            List<String> riskTod = cardiovascular.todItems().stream()
                    .map(DiagnosisSubmitResponse.TodItem::text)
                    .filter(text -> text != null && !text.isBlank())
                    .toList();
            if (!riskTod.isEmpty()) {
                todConclusion = String.join("、", riskTod);
            }
        }

        List<ComprehensiveEvaluationResponse.ConclusionItem> conclusionList = List.of(
                new ComprehensiveEvaluationResponse.ConclusionItem("血压分级", preliminary != null && preliminary.diagnosisTitle() != null ? preliminary.diagnosisTitle() : "暂缺"),
                new ComprehensiveEvaluationResponse.ConclusionItem("风险分层", riskLevel != null ? riskLevel : "暂缺"),
                new ComprehensiveEvaluationResponse.ConclusionItem("靶器官损害", todConclusion),
                new ComprehensiveEvaluationResponse.ConclusionItem("降压目标", objectives != null && objectives.targetValueText() != null ? objectives.targetValueText() : "暂缺")
        );

        java.util.LinkedHashSet<String> manageTagSet = new java.util.LinkedHashSet<>();
        if ("高危".equals(riskLevel) || "极高危".equals(riskLevel)) {
            manageTagSet.add("强化危险因素管理");
            manageTagSet.add("规律药物治疗");
            manageTagSet.add("密切随访复评");
        } else {
            manageTagSet.add("生活方式干预");
            manageTagSet.add("定期血压监测");
            manageTagSet.add("规律随访复评");
        }
        if (objectives != null && objectives.warningList() != null && !objectives.warningList().isEmpty()) {
            manageTagSet.add("关注特殊并发症风险");
        }
        if (objectives != null && objectives.noteList() != null && !objectives.noteList().isEmpty()) {
            manageTagSet.add("结合合并症优化方案");
        }

        List<String> adviceList = new java.util.ArrayList<>();
        if (preliminary != null && preliminary.exams() != null && !preliminary.exams().isEmpty()) {
            adviceList.add("建议补充检查：" + String.join("、", preliminary.exams().stream().limit(3).toList()));
        }
        if (objectives != null && objectives.planList() != null && !objectives.planList().isEmpty()) {
            adviceList.add("当前用药策略重点：" + objectives.planList().get(0));
        }
        if ("极高危".equals(riskLevel)) {
            adviceList.add("建议尽快由上级医院或专科进一步完善综合干预方案。");
        } else if ("高危".equals(riskLevel)) {
            adviceList.add("建议尽快启动或强化药物治疗，并同步管理血脂、血糖、体重等危险因素。");
        } else {
            adviceList.add("继续以生活方式管理为基础，包括限盐、控制体重、规律运动、戒烟限酒。");
        }
        if (adviceList.isEmpty()) {
            adviceList.add("请先完成三个评估模块后查看综合建议。");
        }

        List<ComprehensiveEvaluationResponse.FollowupItem> followupList = List.of(
                new ComprehensiveEvaluationResponse.FollowupItem(
                        "血压监测",
                        ("高危".equals(riskLevel) || "极高危".equals(riskLevel))
                                ? "建议家庭血压每周多次监测，并记录晨起/晚间血压"
                                : "家庭血压每周定期监测，并记录晨起/晚间血压"
                ),
                new ComprehensiveEvaluationResponse.FollowupItem(
                        "门诊随访",
                        ("高危".equals(riskLevel) || "极高危".equals(riskLevel))
                                ? "建议每2-4周复评一次，达标后延长随访间隔"
                                : "建议每3-6个月复评一次，必要时提前复诊"
                ),
                new ComprehensiveEvaluationResponse.FollowupItem("年度检查", "建议复查血脂、血糖、肾功能、尿常规及心电图")
        );

        return new ComprehensiveEvaluationResponse(
                summaryLevel,
                summaryDesc,
                conclusionList,
                List.copyOf(manageTagSet),
                adviceList,
                followupList
        );
    }

    private DiagnosisSubmitResponse getLatestModuleResult(List<DiagnosisRecordResponse> history, String moduleCode) {
        return history.stream()
                .filter(item -> moduleCode.equals(item.moduleCode()))
                .map(DiagnosisRecordResponse::result)
                .findFirst()
                .orElse(null);
    }

    private DiagnosisRecordResponse toRecordResponse(DiagnosisRecord record) {
        if (record == null) {
            return null;
        }
        return new DiagnosisRecordResponse(
                record.getId(),
                record.getPatientId(),
                record.getModuleCode(),
                readFormData(record.getFormDataJson()),
                readResult(record.getResultJson()),
                record.getCreatedAt()
        );
    }

    private Map<String, Object> readFormData(String json) {
        if (json == null || json.isBlank()) {
            return Map.of();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception ex) {
            return Map.of();
        }
    }

    private DiagnosisSubmitResponse readResult(String json) {
        if (json == null || json.isBlank()) {
            return null;
        }
        try {
            return objectMapper.readValue(json, DiagnosisSubmitResponse.class);
        } catch (Exception ex) {
            return null;
        }
    }

    private String writeJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException ex) {
            throw new BusinessException(500, "记录保存失败");
        }
    }

    private void validatePatientId(String patientId) {
        if (patientId == null || patientId.isBlank()) {
            throw new BusinessException(400, "缺少患者标识");
        }
    }
}
