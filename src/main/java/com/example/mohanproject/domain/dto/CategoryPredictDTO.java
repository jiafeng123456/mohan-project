package com.example.mohanproject.domain.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;

@Data
public class CategoryPredictDTO {

    public static final Integer DEFAULT_STATUS = 1;
    private String keyword;
    private Integer filterStatus;
    private String instanceCode;
    private String districtCode;
    private Integer isExpansion;

}
