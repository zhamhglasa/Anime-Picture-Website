package com.picture.picturebacked.model.enums;

import cn.hutool.core.util.ObjUtil;
import lombok.Getter;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;

@Getter
public enum UserRoleEnum {

    USER("用户", "user"),
    ADMIN("管理员", "admin");

    private final String text;

    private final String value;

    private static final Map<String, UserRoleEnum> ENUM_MAP = new HashMap<>();

    UserRoleEnum(String text, String value) {
        this.text = text;
        this.value = value;
    }

    static {
        for (UserRoleEnum role : UserRoleEnum.values()) {
            ENUM_MAP.put(role.value, role);
        }
    }


    /**
     * 根据 value 获取枚举
     *
     * @param value 枚举值的value
     * @return 枚举值
     */
    public static UserRoleEnum getEnumByValue(String value) {
        if (ObjUtil.isEmpty(value)) {
            return null;
        }
//        for (UserRoleEnum anEnum : UserRoleEnum.values()) {
//            if (anEnum.value.equals(value)) {
//                return anEnum;
//            }
//        }
        if (ENUM_MAP.containsKey(value)) {
            return ENUM_MAP.get(value);
        }
        return null;
    }
}
