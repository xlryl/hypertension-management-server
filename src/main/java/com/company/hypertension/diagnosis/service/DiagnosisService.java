package com.company.hypertension.diagnosis.service;

import com.company.hypertension.common.BusinessException;
import com.company.hypertension.diagnosis.dto.DiagnosisSubmitRequest;
import com.company.hypertension.diagnosis.dto.DiagnosisSubmitResponse;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class DiagnosisService {

    public DiagnosisSubmitResponse submit(DiagnosisSubmitRequest request) {
        if (request == null || request.moduleCode() == null || request.moduleCode().isBlank()) {
            throw new BusinessException(400, "缺少模块编码");
        }
        if (!"preliminaryDiagnosis".equals(request.moduleCode())) {
            throw new BusinessException(400, "当前仅支持高血压初步诊断模块");
        }
        return buildPreliminaryDiagnosisResult(request.formData());
    }

    private DiagnosisSubmitResponse buildPreliminaryDiagnosisResult(Map<String, Object> formData) {
        int age = toInt(formData, "age");
        int sbp = toInt(formData, "sbp");
        int dbp = toInt(formData, "dbp");
        Integer hr = toNullableInt(formData, "hr");
        Double ldl = toNullableDouble(formData, "ldl");
        Double egfr = toNullableDouble(formData, "egfr");
        Double hcy = toNullableDouble(formData, "hcy");
        Double uacr = toNullableDouble(formData, "uacr");
        Double potassium = toNullableDouble(formData, "potassium");

        if (age <= 0) {
            throw new BusinessException(400, "年龄不能为空");
        }
        if (sbp <= 0 || dbp <= 0) {
            throw new BusinessException(400, "请完善血压信息");
        }

        boolean hasChd = hasSelection(formData, "hx", "hx_chd");
        boolean hasStroke = hasSelection(formData, "hx", "hx_stroke");
        boolean hasHf = hasSelection(formData, "hx", "hx_hf");
        boolean hasCkd = hasSelection(formData, "hx", "hx_ckd") || (egfr != null && egfr < 60);
        boolean hasDm = hasSelection(formData, "hx", "hx_dm");
        boolean hasAf = hasSelection(formData, "hx", "hx_af");
        boolean hasPad = hasSelection(formData, "hx", "hx_pad");
        boolean hasDyslipidemia = hasSelection(formData, "hx", "hx_dyslipidemia");
        boolean hasGout = hasSelection(formData, "hx", "hx_gout");
        boolean isSmoking = hasSelection(formData, "smoking", "3") || containsLabel(formData, "smokingLabel", "现在吸烟");
        boolean hasFamilyHx = hasSelection(formData, "fh", "fh_earlycvd");

        int rfCount = 0;
        if (isSmoking) rfCount++;
        if (hasFamilyHx) rfCount++;
        if (ldl != null && ldl >= 3.4) rfCount++;
        if (hasDyslipidemia) rfCount++;

        List<String> secClues = buildSecondaryClues(formData, potassium);
        boolean isHType = hcy != null && hcy >= 15;
        int bpGradeNum = determineBpGradeNum(sbp, dbp);
        String bpGrade = determineBpGrade(sbp, dbp);
        boolean isIsh = sbp >= 140 && dbp < 90;
        boolean isElderly = age >= 80;

        String riskLevel = determineRiskLevel(hasChd, hasStroke, hasHf, hasCkd, hasPad, hasDm, bpGradeNum, rfCount, ldl);
        String diagnosisTitle = buildDiagnosisTitle(bpGrade, isIsh, riskLevel, isHType);
        String diagnosisSubtitle = buildDiagnosisSubtitle(isElderly, secClues, hasChd, hasStroke, hasHf, hasCkd, hasDm, hasAf, hasPad);

        return new DiagnosisSubmitResponse(
                diagnosisTitle,
                diagnosisSubtitle,
                riskLevel,
                getRiskDescription(riskLevel),
                buildTodItems(formData, egfr),
                buildTargets(isElderly, hasChd, hasHf, hasCkd, hasDm, hasGout, riskLevel),
                buildExams(formData, ldl, egfr, uacr, hasCkd, hasDm, hasHf, riskLevel, secClues),
                buildDrugs(age, bpGradeNum, hr, isElderly, isHType, hasChd, hasHf, hasCkd, hasDm),
                buildFollowup(riskLevel),
                buildReferral(sbp, dbp, bpGradeNum, riskLevel, secClues),
                List.of(
                        "中国高血压防治指南修订委员会. 中国高血压防治指南(2024年修订版). 中华心血管病杂志, 2024.",
                        "国家心血管病中心. 国家基层高血压防治管理指南(2020版). 中国循环杂志, 2021.",
                        "中国血脂管理指南修订联合专家委员会. 中国血脂管理指南(2023年).",
                        "中华医学会心血管病学分会. 中国心力衰竭诊断和治疗指南(2024年)."
                )
        );
    }

    private int determineBpGradeNum(int sbp, int dbp) {
        if (sbp >= 180 || dbp >= 110) return 3;
        if (sbp >= 160 || dbp >= 100) return 2;
        if (sbp >= 140 || dbp >= 90) return 1;
        return 0;
    }

    private String determineBpGrade(int sbp, int dbp) {
        if (sbp >= 180 || dbp >= 110) {
            return "高血压3级";
        }
        if (sbp >= 160 || dbp >= 100) {
            return "高血压2级";
        }
        if (sbp >= 140 || dbp >= 90) {
            return "高血压1级";
        }
        return "正常高值";
    }

    private String determineRiskLevel(boolean hasChd,
                                      boolean hasStroke,
                                      boolean hasHf,
                                      boolean hasCkd,
                                      boolean hasPad,
                                      boolean hasDm,
                                      int bpGradeNum,
                                      int rfCount,
                                      Double ldl) {
        if (hasChd || hasStroke || hasHf || hasCkd || hasPad || (ldl != null && ldl >= 4.9)) {
            return "极高危";
        }
        if (hasDm || bpGradeNum == 3 || rfCount >= 3) {
            return "高危";
        }
        if (bpGradeNum == 2 || rfCount >= 1) {
            return "中危";
        }
        return "低危";
    }

    private String buildDiagnosisTitle(String bpGrade, boolean isIsh, String riskLevel, boolean isHType) {
        StringBuilder title = new StringBuilder(bpGrade);
        if (isIsh) {
            title.append("（单纯收缩期）");
        }
        title.append(" · ").append(riskLevel).append("组");
        if (isHType) {
            title.append(" · H型");
        }
        return title.toString();
    }

    private String buildDiagnosisSubtitle(boolean isElderly,
                                          List<String> secClues,
                                          boolean hasChd,
                                          boolean hasStroke,
                                          boolean hasHf,
                                          boolean hasCkd,
                                          boolean hasDm,
                                          boolean hasAf,
                                          boolean hasPad) {
        List<String> comorbList = new ArrayList<>();
        if (hasChd) comorbList.add("冠心病");
        if (hasStroke) comorbList.add("脑卒中");
        if (hasHf) comorbList.add("心衰");
        if (hasCkd) comorbList.add("CKD");
        if (hasDm) comorbList.add("糖尿病");
        if (hasAf) comorbList.add("房颤");
        if (hasPad) comorbList.add("外周血管病");

        List<String> parts = new ArrayList<>();
        if (!comorbList.isEmpty()) {
            parts.add("合并：" + String.join("、", comorbList));
        }
        if (isElderly) {
            parts.add("⚠️ ≥80岁老年");
        }
        if (!secClues.isEmpty()) {
            parts.add("⚠️ 继发性高血压线索：" + String.join("、", secClues));
        }
        return String.join(" | ", parts);
    }

    private String getRiskDescription(String riskLevel) {
        return switch (riskLevel) {
            case "低危" -> "10年ASCVD风险 <5%";
            case "中危" -> "10年ASCVD风险 5%-10%";
            case "高危" -> "10年ASCVD风险 10%-20%";
            default -> "10年ASCVD风险 >20%";
        };
    }

    private List<DiagnosisSubmitResponse.TodItem> buildTodItems(Map<String, Object> formData, Double egfr) {
        boolean heartAbnormal = hasSelection(formData, "tod", "tod_lvh") || hasSelection(formData, "ecg", "ecg_lvh");
        boolean heartNormal = hasSelection(formData, "ecg", "ecg_normal");
        boolean brainAbnormal = hasSelection(formData, "tod3", "tod_lacunar");
        boolean brainNormal = hasSelection(formData, "tod3", "tod_brain_none");
        boolean kidneyAbnormal = (egfr != null && egfr < 60) || hasSelection(formData, "tod2", "tod_albuminuria");
        boolean kidneyKnown = egfr != null;
        String fundus = toString(formData, "tod_fundusLabel", toString(formData, "tod_fundus", ""));
        boolean fundusAbnormal = "III级（出血/渗出）".equals(fundus) || "IV级（视乳头水肿）".equals(fundus) || "III级".equals(fundus) || "IV级".equals(fundus);
        boolean fundusNormal = "正常".equals(fundus);
        boolean vesselAbnormal = hasSelection(formData, "tod4", "tod_plaque");

        return List.of(
                new DiagnosisSubmitResponse.TodItem("🫀", "心脏", heartAbnormal ? "abnormal" : (heartNormal ? "normal" : "unknown"), heartAbnormal ? "LVH" : (heartNormal ? "正常" : "待查")),
                new DiagnosisSubmitResponse.TodItem("🧠", "脑", brainAbnormal ? "abnormal" : (brainNormal ? "normal" : "unknown"), brainAbnormal ? "腔隙灶" : (brainNormal ? "正常" : "待查")),
                new DiagnosisSubmitResponse.TodItem("🫘", "肾脏", kidneyAbnormal ? "abnormal" : (kidneyKnown ? "normal" : "unknown"), (egfr != null && egfr < 60) ? "eGFR↓" : (hasSelection(formData, "tod2", "tod_albuminuria") ? "蛋白尿" : (kidneyKnown ? "正常" : "待查"))),
                new DiagnosisSubmitResponse.TodItem("👁️", "眼底", fundusAbnormal ? "abnormal" : (fundusNormal ? "normal" : "unknown"), !fundus.isBlank() ? fundus : "待查"),
                new DiagnosisSubmitResponse.TodItem("🩸", "血管", vesselAbnormal ? "abnormal" : "unknown", vesselAbnormal ? "斑块" : "待查")
        );
    }

    private List<List<String>> buildTargets(boolean isElderly,
                                            boolean hasChd,
                                            boolean hasHf,
                                            boolean hasCkd,
                                            boolean hasDm,
                                            boolean hasGout,
                                            String riskLevel) {
        String bpTarget = "<140/90";
        String bpRef = "指南2024";
        if (isElderly) {
            bpTarget = "<150/90";
            bpRef = "老年章节";
        } else if (hasChd || hasHf || hasCkd || hasDm) {
            bpTarget = "<130/80";
            bpRef = "表5";
        }

        String ldlTarget = "<3.4";
        String ldlRef = "血脂指南2023";
        if ("极高危".equals(riskLevel)) {
            ldlTarget = "<1.8";
            ldlRef = "极高危";
        } else if ("高危".equals(riskLevel)) {
            ldlTarget = "<2.6";
            ldlRef = "高危";
        }

        List<List<String>> targets = new ArrayList<>();
        targets.add(List.of("血压 (mmHg)", bpTarget, bpRef));
        targets.add(List.of("LDL-C (mmol/L)", ldlTarget, ldlRef));
        targets.add(List.of("心率 (次/分)", hasHf ? "<70" : "60-80", hasHf ? "心衰指南" : "指南2024"));
        if (hasDm) targets.add(List.of("HbA1c (%)", "<7.0", "糖尿病指南"));
        if (hasCkd) targets.add(List.of("UACR", "↓≥30%", "CKD章节"));
        if (hasGout) targets.add(List.of("血尿酸 (μmol/L)", "<360", "痛风指南"));
        return targets;
    }

    private List<String> buildExams(Map<String, Object> formData,
                                    Double ldl,
                                    Double egfr,
                                    Double uacr,
                                    boolean hasCkd,
                                    boolean hasDm,
                                    boolean hasHf,
                                    String riskLevel,
                                    List<String> secClues) {
        List<String> exams = new ArrayList<>();
        if (ldl == null) exams.add("血脂四项（TC, TG, LDL-C, HDL-C）");
        if (egfr == null) exams.add("肾功能（肌酐）+ eGFR计算");
        if (hasSelection(formData, "ecg", "ecg_none")) exams.add("心电图");
        if ((hasCkd || hasDm) && uacr == null) exams.add("UACR（尿白蛋白/肌酐比）");
        if (!hasSelection(formData, "opt", "opt_echo") && (hasHf || hasSelection(formData, "tod", "tod_lvh") || hasSelection(formData, "ecg", "ecg_lvh"))) {
            exams.add("超声心动图");
        }
        if (!hasSelection(formData, "opt", "opt_carotid") && ("高危".equals(riskLevel) || "极高危".equals(riskLevel))) {
            exams.add("颈动脉超声");
        }
        if (!hasSelection(formData, "opt", "opt_fundus") && hasDm) {
            exams.add("眼底检查");
        }
        if (!secClues.isEmpty() && !hasSelection(formData, "opt", "opt_renal")) {
            exams.add("肾脏超声（肾动脉、肾上腺）");
        }
        if (!secClues.isEmpty()) {
            exams.add("继发性高血压相关检查");
        }
        return exams;
    }

    private List<DiagnosisSubmitResponse.DrugRecommendation> buildDrugs(int age,
                                                                        int bpGradeNum,
                                                                        Integer hr,
                                                                        boolean isElderly,
                                                                        boolean isHType,
                                                                        boolean hasChd,
                                                                        boolean hasHf,
                                                                        boolean hasCkd,
                                                                        boolean hasDm) {
        List<DiagnosisSubmitResponse.DrugRecommendation> drugs = new ArrayList<>();
        if (isElderly) {
            drugs.add(new DiagnosisSubmitResponse.DrugRecommendation("CCB", "氨氯地平", "老年首选", "指南2024 第6节"));
            drugs.add(new DiagnosisSubmitResponse.DrugRecommendation("利尿剂", "吲达帕胺", "老年ISH适用", "指南2024"));
        } else if (hasChd) {
            drugs.add(new DiagnosisSubmitResponse.DrugRecommendation("ACEI/ARB", "培哚普利", "冠心病保护", "合并冠心病章节"));
            drugs.add(new DiagnosisSubmitResponse.DrugRecommendation("β阻滞剂", "美托洛尔", "减慢心率", "表7"));
        } else if (hasHf) {
            drugs.add(new DiagnosisSubmitResponse.DrugRecommendation("ARNI", "沙库巴曲缬沙坦", "心衰核心药", "心衰指南2024"));
            drugs.add(new DiagnosisSubmitResponse.DrugRecommendation("SGLT2i", "达格列净", "心衰获益", "心衰指南2024"));
            drugs.add(new DiagnosisSubmitResponse.DrugRecommendation("β阻滞剂", "比索洛尔", "改善预后", "心衰指南2024"));
        } else if (hasCkd) {
            drugs.add(new DiagnosisSubmitResponse.DrugRecommendation("ACEI/ARB", "厄贝沙坦", "CKD首选", "合并CKD章节"));
            drugs.add(new DiagnosisSubmitResponse.DrugRecommendation("SGLT2i", "达格列净", "肾脏保护", "表7"));
        } else if (hasDm) {
            drugs.add(new DiagnosisSubmitResponse.DrugRecommendation("ACEI/ARB", "培哚普利", "糖尿病首选", "合并糖尿病章节"));
            drugs.add(new DiagnosisSubmitResponse.DrugRecommendation("CCB", "氨氯地平", "联合首选", "表6"));
        } else {
            drugs.add(new DiagnosisSubmitResponse.DrugRecommendation(age < 60 ? "ACEI/ARB" : "CCB", age < 60 ? "缬沙坦" : "氨氯地平", age < 60 ? "中青年首选" : "老年首选", "药物治疗章节"));
            if (bpGradeNum >= 2) {
                drugs.add(new DiagnosisSubmitResponse.DrugRecommendation("A+C联合", "ARB+CCB", "≥160/100起始联合", "图3"));
            }
        }
        if (hr != null && hr > 80 && drugs.stream().noneMatch(d -> d.cls().contains("β"))) {
            drugs.add(new DiagnosisSubmitResponse.DrugRecommendation("β阻滞剂", "美托洛尔", "心率>80", "表7"));
        }
        if (isHType) {
            drugs.add(new DiagnosisSubmitResponse.DrugRecommendation("叶酸", "依那普利叶酸片", "H型高血压", "H型章节"));
        }
        return drugs;
    }

    private List<String> buildFollowup(String riskLevel) {
        List<String> followup = new ArrayList<>();
        if ("极高危".equals(riskLevel) || "高危".equals(riskLevel)) {
            followup.add("未达标：每2周随访");
            followup.add("达标后：每1-3个月随访");
        } else {
            followup.add("未达标：每4周随访");
            followup.add("达标后：每3个月随访");
        }
        followup.add("内容：血压、心率、药物不良反应、服药依从性");
        followup.add("年度复查：血脂、血糖、肾功能、心电图、UACR");
        return followup;
    }

    private List<String> buildReferral(int sbp, int dbp, int bpGradeNum, String riskLevel, List<String> secClues) {
        List<String> referral = new ArrayList<>();
        if (sbp >= 180 || dbp >= 110) referral.add("≥180/110+靶器官损害 → 高血压急症转诊");
        if ("极高危".equals(riskLevel)) referral.add("极高危 → 上级医院制定方案");
        if (bpGradeNum == 3) referral.add("3级高血压 → 排除继发性");
        if (!secClues.isEmpty()) referral.add("继发性线索 → 专科检查");
        referral.add("≥3药不达标 → 难治性高血压转诊");
        return referral;
    }

    private List<String> buildSecondaryClues(Map<String, Object> formData, Double potassium) {
        List<String> secClues = new ArrayList<>();
        if (hasSelection(formData, "sec", "sec_osa")) secClues.add("睡眠呼吸暂停");
        if (hasSelection(formData, "sec", "sec_muscle")) secClues.add("肌无力/软瘫");
        if (hasSelection(formData, "sec", "sec_pheo")) secClues.add("阵发性头痛/心悸/多汗");
        if (hasSelection(formData, "sec", "sec_young")) secClues.add("年龄线索");
        if (hasSelection(formData, "sec", "sec_resistant")) secClues.add("难治性高血压");
        if (potassium != null && potassium < 3.5) secClues.add("低钾血症");
        return secClues;
    }

    private boolean hasSelection(Map<String, Object> formData, String key, String value) {
        if (formData == null || value == null) return false;
        Object raw = formData.get(key);
        if (raw instanceof List<?> list) {
            for (Object item : list) {
                if (value.equals(String.valueOf(item))) {
                    return true;
                }
            }
            return false;
        }
        if (raw != null) {
            return value.equals(String.valueOf(raw));
        }
        return false;
    }

    private boolean containsLabel(Map<String, Object> formData, String key, String text) {
        String value = toString(formData, key, "");
        return !value.isBlank() && value.contains(text);
    }

    private String toString(Map<String, Object> formData, String key, String defaultValue) {
        if (formData == null) return defaultValue;
        Object value = formData.get(key);
        if (value == null) return defaultValue;
        String str = String.valueOf(value).trim();
        return str.isEmpty() ? defaultValue : str;
    }

    private int toInt(Map<String, Object> formData, String key) {
        Integer value = toNullableInt(formData, key);
        return value == null ? 0 : value;
    }

    private Integer toNullableInt(Map<String, Object> formData, String key) {
        Double value = toNullableDouble(formData, key);
        if (value == null) return null;
        return (int) Math.round(value);
    }

    private Double toNullableDouble(Map<String, Object> formData, String key) {
        if (formData == null) return null;
        Object value = formData.get(key);
        if (value == null) return null;
        if (value instanceof Number number) {
            return number.doubleValue();
        }
        try {
            String str = String.valueOf(value).trim();
            if (str.isEmpty()) {
                return null;
            }
            return Double.parseDouble(str);
        } catch (Exception ex) {
            return null;
        }
    }

    @SuppressWarnings("unchecked")
    private List<String> toStringList(Map<String, Object> formData, String key) {
        if (formData == null) return List.of();
        Object value = formData.get(key);
        if (!(value instanceof List<?> list)) {
            return List.of();
        }
        List<String> result = new ArrayList<>();
        for (Object item : list) {
            if (item != null) {
                result.add(String.valueOf(item));
            }
        }
        return result;
    }
}
