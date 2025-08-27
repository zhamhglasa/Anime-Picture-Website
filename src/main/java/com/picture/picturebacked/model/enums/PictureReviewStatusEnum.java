package com.picture.picturebacked.model.enums;

import cn.hutool.core.util.ObjUtil;
import lombok.Getter;

import java.util.HashMap;
import java.util.Map;

@Getter
public enum PictureReviewStatusEnum {
    REVIEWING("待审核", 0),
    PASS("通过", 1),
    REJECT("拒绝", 2);

    private final String text;
    private final int value;

    private static final Map<Integer, PictureReviewStatusEnum> ENUM_MAP = new HashMap<>();

    PictureReviewStatusEnum(String text, int value) {
        this.text = text;
        this.value = value;
    }


    static {
        for (PictureReviewStatusEnum value : PictureReviewStatusEnum.values()) {
            ENUM_MAP.put(value.value, value);
        }
    }
    /**
     * 根据 value 获取枚举
     */
    public static PictureReviewStatusEnum getEnumByValue(Integer value) {
        if (ObjUtil.isEmpty(value)) {
            return null;
        }
        if (ENUM_MAP.containsKey(value)) {
            return ENUM_MAP.get(value);
        }
        return null;
    }
}

