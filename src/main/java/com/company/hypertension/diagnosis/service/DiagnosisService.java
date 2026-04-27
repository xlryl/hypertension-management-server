package com.company.hypertension.diagnosis.service;

import com.company.hypertension.common.BusinessException;
import com.company.hypertension.diagnosis.dto.DiagnosisSubmitRequest;
import com.company.hypertension.diagnosis.dto.DiagnosisSubmitResponse;
import com.company.hypertension.diagnosis.service.DiagnosisRecordService;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class DiagnosisService {

    private final DiagnosisRecordService diagnosisRecordService;

    public DiagnosisService(DiagnosisRecordService diagnosisRecordService) {
        this.diagnosisRecordService = diagnosisRecordService;
    }

    public DiagnosisSubmitResponse submit(DiagnosisSubmitRequest request) {
        if (request == null || request.moduleCode() == null || request.moduleCode().isBlank()) {
            throw new BusinessException(400, "缺少模块编码");
        }
        DiagnosisSubmitResponse response = switch (request.moduleCode()) {
            case "preliminaryDiagnosis" -> buildPreliminaryDiagnosisResult(request.formData());
            case "cardiovascularRisk" -> buildCardiovascularRiskResult(request.formData());
            case "objectivesAndMedication" -> buildObjectivesAndMedicationResult(request.formData());
            default -> throw new BusinessException(400, "当前模块暂未支持");
        };
        diagnosisRecordService.saveRecord(request, response);
        return response;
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
                ),
                null,
                null,
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                null,
                null,
                null,
                List.of(),
                List.of(),
                List.of(),
                List.of()
        );
    }

    private DiagnosisSubmitResponse buildCardiovascularRiskResult(Map<String, Object> formData) {
        int age = toInt(formData, "age");
        String gender = toString(formData, "genderLabel", toString(formData, "gender", ""));
        int sbp = toInt(formData, "sbp");
        int dbp = toInt(formData, "dbp");
        if (sbp <= 0 || dbp <= 0) {
            throw new BusinessException(400, "请完善血压信息");
        }

        int bpGradeNum = determineBpGradeNum(sbp, dbp);
        String bpGradeText = buildCvdBpGradeText(sbp, dbp, bpGradeNum);

        List<String> rfList = new ArrayList<>();
        if (bpGradeNum > 0) rfList.add("高血压" + bpGradeNum + "级");
        if (hasCvdAgeRisk(formData, age, gender)) rfList.add("年龄");
        if (hasAnySelection(formData, "rf2")) rfList.add("吸烟/被动吸烟");
        Double fbg = toNullableDouble(formData, "fbg");
        Double ppg = toNullableDouble(formData, "ppg");
        if (hasAnySelection(formData, "rf3") || inRange(fbg, 6.1, 6.9) || inRange(ppg, 7.8, 11.0)) rfList.add("糖耐量受损/空腹血糖异常");
        Double tc = toNullableDouble(formData, "tc");
        Double ldl = toNullableDouble(formData, "ldl");
        Double hdl = toNullableDouble(formData, "hdl");
        if ((tc != null && tc >= 5.2) || (ldl != null && ldl >= 3.4) || (hdl != null && hdl < 1.0)) rfList.add("血脂异常");
        if (hasAnySelection(formData, "rf4")) rfList.add("早发CVD家族史(<50岁)");
        Double waist = toNullableDouble(formData, "waist");
        Double bmi = toNullableDouble(formData, "bmi");
        if (("男".equals(gender) && waist != null && waist >= 90) || ("女".equals(gender) && waist != null && waist >= 85) || (bmi != null && bmi >= 28)) rfList.add("腹型肥胖/肥胖");
        Double hcy = toNullableDouble(formData, "hcy");
        if (hasAnySelection(formData, "rf5") || (hcy != null && hcy >= 15)) rfList.add("高同型半胱氨酸血症");
        Double ua = toNullableDouble(formData, "ua");
        if (("男".equals(gender) && ua != null && ua >= 420) || ("女".equals(gender) && ua != null && ua >= 360)) rfList.add("高尿酸血症");
        Integer hr = toNullableInt(formData, "hr");
        if (hr != null && hr >= 80) rfList.add("心率增快(≥80次/min)");
        int rfCount = rfList.size();

        List<String> todList = new ArrayList<>();
        if (hasAnySelection(formData, "tod")) todList.add("左室肥厚");
        Double imt = toNullableDouble(formData, "imt");
        if (hasAnySelection(formData, "tod2") || (imt != null && imt >= 0.9)) todList.add("颈动脉IMT≥0.9mm/斑块");
        if (hasAnySelection(formData, "tod3")) todList.add("动脉僵硬度↑");
        Double abi = toNullableDouble(formData, "abi");
        if (abi != null && abi < 0.9) todList.add("ABI<0.9");
        Double egfr = toNullableDouble(formData, "egfr");
        Double cr = toNullableDouble(formData, "cr");
        if (inRange(egfr, 30, 59)
                || ("男".equals(gender) && inRange(cr, 115, 133))
                || ("女".equals(gender) && inRange(cr, 107, 124))) {
            todList.add("eGFR 30-59或肌酐轻度↑");
        }
        Double uacr = toNullableDouble(formData, "uacr");
        if (inRange(uacr, 30, 300)) todList.add("微量白蛋白尿");
        boolean hasTod = !todList.isEmpty();

        List<String> compList = new ArrayList<>();
        if (hasAnySelection(formData, "comp")) compList.add("脑血管疾病");
        if (hasAnySelection(formData, "comp2")) compList.add("心脏疾病");
        if (hasAnySelection(formData, "comp3")) compList.add("肾脏疾病");
        if (hasAnySelection(formData, "comp4")) compList.add("外周血管病");
        if (hasAnySelection(formData, "comp5")) compList.add("视网膜病变");
        boolean hasDm = hasAnySelection(formData, "comp6");
        if (hasDm) compList.add("糖尿病");
        boolean hasCvd = !compList.isEmpty() && !(compList.size() == 1 && compList.contains("糖尿病"));

        String level;
        String desc;
        List<String> logic = new ArrayList<>();
        if (hasCvd) {
            level = "极高危";
            desc = "10年心血管事件风险 >20%";
            logic.add("存在临床并发症(脑血管病/心脏病/肾脏病/外周血管病/严重视网膜病变)");
        } else if (hasDm || bpGradeNum == 3 || (hasTod && bpGradeNum >= 2) || (rfCount >= 3 && bpGradeNum >= 1)) {
            level = "高危";
            desc = "10年心血管事件风险 10-20%";
            if (hasDm) logic.add("合并糖尿病");
            if (bpGradeNum == 3) logic.add("3级高血压");
            if (hasTod && bpGradeNum >= 2) logic.add("2-3级高血压+靶器官损害");
            if (rfCount >= 3 && bpGradeNum >= 1) logic.add("1-3级高血压+≥3个危险因素");
        } else if (hasTod || (bpGradeNum == 2 && rfCount == 0) || (bpGradeNum == 1 && rfCount >= 1)) {
            level = "中危";
            desc = "10年心血管事件风险 5-10%";
            if (hasTod) logic.add("存在靶器官损害");
            if (bpGradeNum == 2 && rfCount == 0) logic.add("2级高血压无其他危险因素");
            if (bpGradeNum == 1 && rfCount >= 1) logic.add("1级高血压+1-2个危险因素");
        } else {
            level = "低危";
            desc = "10年心血管事件风险 <5%";
            logic.add("1级高血压且无其他危险因素/靶器官损害/并发症");
        }

        return new DiagnosisSubmitResponse(
                "心血管风险分层结果",
                "依据表9 影响高血压患者心血管预后的重要因素",
                level,
                desc,
                buildCvdTodItems(todList),
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                List.of(
                        "中国高血压防治指南修订委员会. 中国高血压防治指南(2024年修订版).",
                        "国家心血管病中心. 国家基层高血压防治管理指南(2020版)."
                ),
                bpGradeText,
                rfCount,
                buildTagItems(rfList, "orange", "无显著危险因素", "green"),
                buildTagItems(compList, "red", "无临床并发症", "green"),
                logic,
                buildCvdManagement(level),
                null,
                null,
                null,
                List.of(),
                List.of(),
                List.of(),
                List.of()
        );
    }

    private String buildCvdBpGradeText(int sbp, int dbp, int bpGradeNum) {
        return switch (bpGradeNum) {
            case 3 -> sbp + "/" + dbp + " mmHg - 高血压3级";
            case 2 -> sbp + "/" + dbp + " mmHg - 高血压2级";
            case 1 -> sbp + "/" + dbp + " mmHg - 高血压1级";
            default -> sbp + "/" + dbp + " mmHg - 血压正常或正常高值";
        };
    }

    private boolean hasCvdAgeRisk(Map<String, Object> formData, int age, String gender) {
        return hasAnySelection(formData, "rf")
                || ("男".equals(gender) && age > 55)
                || ("女".equals(gender) && age > 65);
    }

    private List<DiagnosisSubmitResponse.TodItem> buildCvdTodItems(List<String> todList) {
        if (todList.isEmpty()) {
            return List.of(new DiagnosisSubmitResponse.TodItem("🫀", "靶器官", "normal", "无靶器官损害"));
        }
        List<DiagnosisSubmitResponse.TodItem> items = new ArrayList<>();
        for (String item : todList) {
            items.add(new DiagnosisSubmitResponse.TodItem("🫀", "靶器官", "abnormal", item));
        }
        return items;
    }

    private List<List<String>> buildCvdManagement(String level) {
        List<List<String>> management = new ArrayList<>();
        if ("极高危".equals(level)) {
            management.add(List.of("血压目标", "<130/80 mmHg"));
            management.add(List.of("药物治疗", "立即启动，优先联合用药"));
            management.add(List.of("随访", "未达标每2周，达标后每1-3月"));
            management.add(List.of("转诊", "建议上级医院综合治疗"));
        } else if ("高危".equals(level)) {
            management.add(List.of("血压目标", "<130/80 mmHg"));
            management.add(List.of("药物治疗", "立即或短期观察后启动"));
            management.add(List.of("随访", "未达标每2周，达标后每1-3月"));
            management.add(List.of("生活方式", "强化干预+药物治疗"));
        } else if ("中危".equals(level)) {
            management.add(List.of("血压目标", "<140/90 mmHg"));
            management.add(List.of("药物治疗", "观察1-3月后考虑"));
            management.add(List.of("随访", "每月随访"));
            management.add(List.of("生活方式", "强化生活方式干预"));
        } else {
            management.add(List.of("血压目标", "<140/90 mmHg"));
            management.add(List.of("干预", "生活方式干预为主"));
            management.add(List.of("随访", "每3-6月"));
            management.add(List.of("监测", "定期监测血压和危险因素"));
        }
        return management;
    }

    private DiagnosisSubmitResponse buildObjectivesAndMedicationResult(Map<String, Object> formData) {
        String name = toString(formData, "name", "患者");
        int age = toInt(formData, "age");
        String gender = toString(formData, "genderLabel", toString(formData, "gender", "未填"));
        String bpSource = toString(formData, "bpSource", "office");
        String bpSourceLabel = toString(formData, "bpSourceLabel", bpSource);
        Double sbpInput = toNullableDouble(formData, "sbp");
        Double dbpInput = toNullableDouble(formData, "dbp");
        Double egfr = toNullableDouble(formData, "egfr");
        if (sbpInput == null || dbpInput == null) {
            throw new BusinessException(400, "请完善血压信息");
        }

        double sbp = sbpInput;
        double dbp = dbpInput;
        String bpNote = "";
        if ("home".equals(bpSource) || "abpm_day".equals(bpSource) || "abpm_24h".equals(bpSource)) {
            sbp += 5;
            dbp += 5;
            bpNote = "(" + ("home".equals(bpSource) ? "家庭" : "动态") + "血压" + trimZero(sbpInput) + "/" + trimZero(dbpInput) + "换算)";
        } else if ("abpm_night".equals(bpSource)) {
            sbp += 10;
            dbp += 10;
            bpNote = "(动态夜间血压" + trimZero(sbpInput) + "/" + trimZero(dbpInput) + "换算)";
        }

        int targetSbp = 140;
        int targetDbp = 90;
        String targetReason = "一般高血压患者：<140/90；<130/80(可耐受)";
        List<String> planList = new ArrayList<>();
        List<String> warningList = new ArrayList<>();
        List<String> noteList = new ArrayList<>();
        List<String> diseaseNames = new ArrayList<>();

        if (hasAnySelection(formData, "comp")) {
            if (containsAnyToken(formData, "comp", "dementia", "痴呆")) {
                targetSbp = 150; targetDbp = 90;
                targetReason = "严重认知障碍/痴呆：<150/90";
                diseaseNames.add("严重认知障碍/痴呆");
            } else if (containsAnyToken(formData, "comp", "stroke", "cognitive", "脑卒中", "认知")) {
                targetSbp = 140; targetDbp = 90;
                targetReason = "脑卒中(稳定期)/认知障碍：<140/90；<130/80(可耐受)";
                if (containsAnyToken(formData, "comp", "stroke", "脑卒中")) diseaseNames.add("脑卒中(稳定期)");
                if (containsAnyToken(formData, "comp", "cognitive", "认知")) diseaseNames.add("认知障碍");
            }
        }

        if (hasAnySelection(formData, "comp2")) {
            if (containsAnyToken(formData, "comp2", "stable", "稳定")) {
                targetSbp = 140; targetDbp = 90;
                targetReason = "稳定性冠心病：<140/90；<130/80(可耐受)";
                planList.add("A、B、C均可，必要时可加用D");
                diseaseNames.add("稳定性冠心病");
            }
            if (containsAnyToken(formData, "comp2", "nstemi", "非st")) {
                targetSbp = 140; targetDbp = 90;
                targetReason = "非ST抬高心梗：<140/90；<130/80(可耐受)";
                planList.add("优选B(β阻滞剂)、C(CCB)");
                diseaseNames.add("非ST抬高心梗");
            }
            if (containsAnyToken(formData, "comp2", "stemi", "st抬高")) {
                planList.add("ST抬高心梗：优选A(ACEI/ARB)、B(β阻滞剂)");
                diseaseNames.add("ST抬高心梗");
            }
            if (containsAnyToken(formData, "comp2", "lvh", "射血分数", "ef")) {
                planList.add("合并LVH和射血分数降低可加ANRI(沙库巴曲缬沙坦)");
                diseaseNames.add("LVH+射血分数降低");
            }
        }

        if (hasAnySelection(formData, "comp3")) {
            if (containsAnyToken(formData, "comp3", "severe", "终末", "进展")) {
                targetReason = "进展期或终末期心衰：血压不宜过低";
                warningList.add("进展期或终末期心衰血压不宜过低");
                diseaseNames.add("进展期/终末期心衰");
            } else if (containsAnyToken(formData, "comp3", "hfref", "降低型")) {
                targetSbp = 130; targetDbp = 80;
                targetReason = "射血分数降低型心衰(HFrEF)：<130/80";
                planList.add("优选ANRI/A、B、MRA、袢利尿剂(五联)");
                planList.add("沙库巴曲缬沙坦+β阻滞剂+螺内酯+袢利尿剂");
                diseaseNames.add("HFrEF");
            } else if (containsAnyToken(formData, "comp3", "hfpef", "保留型")) {
                targetSbp = 140; targetDbp = 90;
                targetReason = "射血分数保留型心衰(HFpEF)：<140/90；<130/80(可耐受)";
                planList.add("ANRI/ARB、D(利尿剂)、MRA");
                diseaseNames.add("HFpEF");
            }
        }

        if (hasAnySelection(formData, "comp4")) {
            if (containsAnyToken(formData, "comp4", "pad", "下肢")) {
                targetSbp = 140; targetDbp = 90;
                targetReason = "下肢血管病变：<140/90；<130/80(可耐受)";
                planList.add("优选A类，可联合C、D，必要时加用B");
                diseaseNames.add("下肢血管病");
            }
            if (containsAnyToken(formData, "comp4", "carotid", "颈动脉")) {
                planList.add("颈动脉狭窄：优选A、C");
                diseaseNames.add("颈动脉狭窄");
            }
            if (containsAnyToken(formData, "comp4", "bilateral", "70%")) {
                targetReason = "双侧颈动脉狭窄>70%：血压目标放宽";
                warningList.add("双侧颈动脉狭窄>70%血压目标需放宽，避免脑灌注不足");
                diseaseNames.add("双侧颈动脉狭窄>70%");
            }
        }

        if (hasAnySelection(formData, "comp5")) {
            if (containsAnyToken(formData, "comp5", "no", "无蛋白", "无蛋白尿")) {
                targetSbp = 140; targetDbp = 90;
                targetReason = "CKD无蛋白尿：<140/90；<130/80(可耐受)";
                noteList.add("易发生夜间高血压，建议动态血压测量");
                if (egfr != null && egfr >= 20) noteList.add("eGFR≥20建议使用SGLT2i");
                diseaseNames.add("CKD无蛋白尿");
            }
            if (containsAnyToken(formData, "comp5", "pro", "蛋白", "中重度")) {
                targetSbp = 130; targetDbp = 80;
                targetReason = "CKD有蛋白尿(中/重度)：>130/80开始降压，建议<130/80，可更低";
                planList.add("应包括A类(ACEI/ARB)，关注肌酐和血钾");
                warningList.add("CKD伴蛋白尿需密切监测肾功能和血钾");
                diseaseNames.add("CKD伴中/重度蛋白尿");
            }
        }

        if (hasAnySelection(formData, "comp6")) {
            if (containsAnyToken(formData, "comp6", "dm_elderly", "老年", "严重chd")) {
                targetSbp = 140; targetDbp = 90;
                targetReason = "糖尿病(老年或严重CHD)：可放宽为<140/90";
                diseaseNames.add("糖尿病(老年/严重CHD)");
            }
            if (containsAnyToken(formData, "comp6", "dm", "糖尿病") && !containsAnyToken(formData, "comp6", "dm_elderly", "老年", "严重chd")) {
                targetSbp = 130; targetDbp = 80;
                targetReason = "糖尿病：<130/80";
                planList.add("以A类(ACEI/ARB)为基础，可联用其他(不推荐利尿剂联合选择性β阻滞剂)");
                planList.add("推荐SGLT2i和GLP-1RA，有适当降压作用");
                warningList.add("反复低血糖慎用B类(β阻滞剂)");
                warningList.add("高尿酸慎用D类利尿剂(小剂量)");
                diseaseNames.add("糖尿病");
            }
            if (containsAnyToken(formData, "comp6", "obesity", "肥胖")) {
                targetSbp = 140; targetDbp = 90;
                targetReason = "肥胖：<140/90；<130/80(可耐受)";
                planList.add("A、C；注意B和D的代谢副作用");
                diseaseNames.add("肥胖");
            }
            if (containsAnyToken(formData, "comp6", "metabolic", "代谢")) {
                planList.add("优选A类，可联用其他，注意代谢副作用");
                diseaseNames.add("代谢综合征");
            }
        }

        if (hasAnySelection(formData, "comp7")) {
            if (containsAnyToken(formData, "comp7", "cancer", "肿瘤")) {
                targetSbp = 140; targetDbp = 90;
                targetReason = "恶性肿瘤：<140/90，合并T2D、CKD<130/80";
                planList.add("优选A或二氢吡啶C，避免非二氢吡啶类");
                diseaseNames.add("恶性肿瘤");
            }
            if (containsAnyToken(formData, "comp7", "copd")) {
                planList.add("无需调整治疗方案，必要时可选择β1阻滞剂");
                warningList.add("COPD不推荐用非选择性β阻滞剂");
                diseaseNames.add("COPD");
            }
            if (containsAnyToken(formData, "comp7", "hyperthyroid", "甲亢")) {
                planList.add("甲亢：非选择性β阻滞剂");
                diseaseNames.add("甲亢");
            }
            if (containsAnyToken(formData, "comp7", "sle")) {
                planList.add("SLE：A类(ACEI/ARB)");
                diseaseNames.add("SLE");
            }
            if (containsAnyToken(formData, "comp7", "scleroderma", "硬化")) {
                planList.add("系统性硬化易发生高血压亚急症/急症，优选ACEI，可联合C或D，避免使用B");
                warningList.add("系统性硬化症需警惕高血压急症发生");
                diseaseNames.add("系统性硬化症");
            }
            if (containsAnyToken(formData, "comp7", "drug", "药物")) {
                planList.add("药物引起(来氟米特、环孢素A、他克莫司等)→C类联合其他(注意环孢素浓度)");
                planList.add("激素、NSAIDS→A、C、D");
                noteList.add("药物引起的高血压需积极治疗原发病，针对病因选择用药");
                diseaseNames.add("药物引起的高血压");
            }
        }

        if (hasAnySelection(formData, "elderly") || age > 80) {
            targetSbp = 150;
            targetDbp = 90;
            targetReason = "老年人(>80岁)：>150/90开始降压，建议<150/90，可耐受可<140/90";
            diseaseNames.add("老年人(>80岁)");
        }

        if (diseaseNames.isEmpty()) {
            planList.add("优选长效降压药，每日1次");
            planList.add("可选A(ACEI/ARB)、C(CCB)、D(利尿剂)");
            diseaseNames.add("无特殊合并症");
        }

        return new DiagnosisSubmitResponse(
                "个体化血压管理目标",
                targetReason,
                null,
                null,
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                List.of("国家心血管病中心. 国家基层高血压防治管理指南(2020版)."),
                null,
                null,
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                name + "，" + age + "岁，" + gender + "性",
                "诊室血压：" + trimZero(sbp) + "/" + trimZero(dbp) + " mmHg" + (bpNote.isBlank() ? "" : " " + bpNote),
                "< " + targetSbp + "/" + targetDbp + " mmHg",
                buildTagItems(diseaseNames, "purple", "无特殊合并症", "green"),
                planList,
                warningList,
                noteList
        );
    }

    private String trimZero(double value) {
        if (value == (long) value) {
            return String.valueOf((long) value);
        }
        return String.valueOf(value);
    }

    private List<DiagnosisSubmitResponse.TagItem> buildTagItems(List<String> items, String tagType, String emptyText, String emptyType) {
        if (items == null || items.isEmpty()) {
            return List.of(new DiagnosisSubmitResponse.TagItem(emptyText, emptyType));
        }
        List<DiagnosisSubmitResponse.TagItem> result = new ArrayList<>();
        for (String item : items) {
            result.add(new DiagnosisSubmitResponse.TagItem(item, tagType));
        }
        return result;
    }

    private boolean containsAnyToken(Map<String, Object> formData, String key, String... tokens) {
        List<String> values = toStringList(formData, key);
        if (values.isEmpty() || tokens == null || tokens.length == 0) {
            return false;
        }
        for (String value : values) {
            String lower = String.valueOf(value).toLowerCase();
            for (String token : tokens) {
                if (token != null && !token.isBlank() && lower.contains(token.toLowerCase())) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean hasAnySelection(Map<String, Object> formData, String key) {
        return !toStringList(formData, key).isEmpty();
    }

    private boolean inRange(Double value, double min, double max) {
        return value != null && value >= min && value <= max;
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
