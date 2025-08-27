package com.picture.picturebacked;

import cn.hutool.core.util.StrUtil;
import com.picture.picturebacked.model.enums.PictureSuffixEnum;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class CodeTest {

    @Test
    public void dateFormatTest () {
        // 获取当前日期
        LocalDate currentDate = LocalDate.now();
        // 定义格式化器
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
        // 格式化日期为时间戳
        String dateTimestamp = currentDate.format(formatter);
        System.out.println(dateTimestamp);
    }


    @Test
    public void suffixTest () {
        // 允许的文件类型
        List<String> suffixList = PictureSuffixEnum.suffixList();
        for (int i = 0; i < suffixList.size(); i++) {
            String suffixAfter = StrUtil.subAfter(suffixList.get(i), ".", true);
            String contentTypeAllow = "image/" + suffixAfter;
            suffixList.set(i, contentTypeAllow);
        }
        System.out.println(suffixList);
    }
}
