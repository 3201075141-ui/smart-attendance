package com.qingyi.smartattendance.utils;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.bean.copier.CopyOptions;
import cn.hutool.core.util.StrUtil;

public class MyBeanUtil {
    /**
     * 只复制源对象中非空、非空格的字段到目标对象
     * 对字符串字段：非null且非空白字符才复制
     * 对其他类型字段：非null才复制
     */
    public static void copyNonNullProperties(Object source, Object target) {
        if (source == null || target == null) {
            return;
        }

        // 创建复制选项：忽略空值和空白字符串
        CopyOptions copyOptions = CopyOptions.create()
                .setIgnoreNullValue(true)  // 忽略null值
                .setIgnoreError(true)      // 忽略错误
                .setFieldValueEditor((fieldName, value) -> {
                    // 对字符串进行特殊处理：空字符串转为null，这样会被忽略
                    if (value instanceof CharSequence) {
                        String strValue = value.toString();
                        return StrUtil.isNotBlank(strValue) ? strValue : null;
                    }
                    return value;
                });

        // 复制属性
        BeanUtil.copyProperties(source, target, copyOptions);
    }
}
