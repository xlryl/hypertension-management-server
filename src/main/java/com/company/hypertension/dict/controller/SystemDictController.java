package com.company.hypertension.dict.controller;

import com.company.hypertension.common.ApiResponse;
import com.company.hypertension.dict.dto.AllBizDictResponse;
import com.company.hypertension.dict.service.BizDictService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/system/dict/data")
public class SystemDictController {

    private final BizDictService bizDictService;

    public SystemDictController(BizDictService bizDictService) {
        this.bizDictService = bizDictService;
    }

    @GetMapping("/all")
    public ApiResponse<AllBizDictResponse> getAll() {
        return ApiResponse.success(bizDictService.getAllBizDict());
    }
}
