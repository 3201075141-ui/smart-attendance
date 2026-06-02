package com.qingyi.smartattendance.domain.result;

import com.qingyi.smartattendance.common.exception.ErrorCode;
import lombok.Data;

import java.io.Serializable;

/**
 * 后端统一返回结果
 * @param <T>
 */
@Data
public class Result<T> implements Serializable {

    private Integer code; //编码：1成功，0和其它数字为失败
    private String msg; //错误信息
    private T data; //数据

    public static <T> Result<T> success() {
        Result<T> result = new Result<T>();
        result.code = 200;
        return result;
    }

    public static <T> Result<T> success(T object) {
        Result<T> result = new Result<T>();
        result.data = object;
        result.code = 200;
        return result;
    }

    /**
     * 最基本的错误返回（只有一个msg参数）
     */
    public static <T> Result<T> error(String msg) {
        Result<T> result = new Result<>();
        result.msg = msg;
        result.code = 0; // 默认错误码
        return result;
    }

    /**
     * 带错误码的错误返回
     */
    public static <T> Result<T> error(Integer code, String msg) {
        Result<T> result = new Result<>();
        result.code = code;
        result.msg = msg;
        return result;
    }

    /**
     * 使用ErrorCode枚举的错误返回
     */
    public static <T> Result<T> error(ErrorCode errorCode) {
        Result<T> result = new Result<>();
        result.code = errorCode.getCode();
        result.msg = errorCode.getMessage();
        return result;
    }

    /**
     * 使用ErrorCode枚举和自定义消息的错误返回
     */
    public static <T> Result<T> error(ErrorCode errorCode, String customMsg) {
        Result<T> result = new Result<>();
        result.code = errorCode.getCode();
        result.msg = customMsg;
        return result;
    }

}
