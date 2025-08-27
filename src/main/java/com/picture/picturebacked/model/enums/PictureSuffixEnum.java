package com.picture.picturebacked.model.enums;

import cn.hutool.core.util.ObjUtil;
import lombok.Getter;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Getter
public enum PictureSuffixEnum {
    JPG(".jpg"),
    JPEG(".jpeg"),
    PNG(".png"),
    GIF(".gif"),
    BMP(".bmp"),
    WEBP(".webp");

    private final String value;
    private static final Map<String, PictureSuffixEnum> ENUM_MAP = new HashMap<>();

    PictureSuffixEnum(String value) {
        this.value = value;
    }

    static {
        for (PictureSuffixEnum pictureSuffixEnum : PictureSuffixEnum.values()) {
            ENUM_MAP.put(pictureSuffixEnum.value, pictureSuffixEnum);
        }
    }

    /**
     * 获取所有的后缀，封装到一个List集合中
     */
    public static List<String> suffixList() {
        List<String> suffixList = new ArrayList<>();
        ENUM_MAP.forEach((key, value) -> {
            suffixList.add(key);
        });
        return suffixList;
    }

    public static PictureSuffixEnum getEnumByValue(String value) {
        if (ObjUtil.isEmpty(value)) {
            return null;
        }
        if (ENUM_MAP.containsKey(value)) {
            return ENUM_MAP.get(value);
        }
        return null;
    }
}
