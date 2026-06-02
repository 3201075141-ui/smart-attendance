package com.qingyi.smartattendance.service.Impl;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.qingyi.smartattendance.domain.dto.HolidayApiResponse;
import lombok.extern.slf4j.Slf4j;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
public class HolidayApiService {

    @Value("${holiday.api.base-url}")
    private String baseUrl;

    @Value("${holiday.api.timeout-seconds}")
    private int timeoutSeconds;

    private final OkHttpClient httpClient;
    private final ObjectMapper objectMapper;
    private final DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    public HolidayApiService() {
        this.httpClient = new OkHttpClient.Builder()
                .connectTimeout(timeoutSeconds, TimeUnit.SECONDS)
                .readTimeout(timeoutSeconds, TimeUnit.SECONDS)
                .writeTimeout(timeoutSeconds, TimeUnit.SECONDS)
                .build();

        this.objectMapper = new ObjectMapper();
        // 配置 ObjectMapper 忽略未知字段
        this.objectMapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
    }

    /**
     * 获取指定年份的节假日数据
     */
    public HolidayApiResponse getYearHolidays(int year) throws Exception {
        String url = baseUrl + "year?year=" + year;
        log.info("调用节假日API获取{}年数据，URL: {}", year, url);

        Request request = new Request.Builder()
                .url(url)
                .get()
                .build();

        try (Response response = httpClient.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                throw new RuntimeException("节假日API调用失败，状态码: " + response.code());
            }

            String responseBody = response.body().string();
            HolidayApiResponse apiResponse = objectMapper.readValue(responseBody, HolidayApiResponse.class);

            if (apiResponse.getCode() != 0) {
                throw new RuntimeException("节假日API返回错误: " + apiResponse.getMsg());
            }

            log.info("成功获取{}年节假日数据，共{}条记录", year,
                    apiResponse.getData() != null ? apiResponse.getData().length : 0);
            return apiResponse;
        }
    }

    /**
     * 获取指定月份的节假日数据
     */
    public HolidayApiResponse getMonthHolidays(int year, int month) throws Exception {
        String url = String.format("%smonth?year=%d&month=%02d", baseUrl, year, month);
        log.info("调用节假日API获取{}-{}月数据，URL: {}", year, month, url);

        Request request = new Request.Builder()
                .url(url)
                .get()
                .build();

        try (Response response = httpClient.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                throw new RuntimeException("节假日API调用失败，状态码: " + response.code());
            }

            String responseBody = response.body().string();
            return objectMapper.readValue(responseBody, HolidayApiResponse.class);
        }
    }

    /**
     * 获取指定日期的节假日数据
     */
    public HolidayApiResponse getDayHoliday(LocalDate date) throws Exception {
        String dateStr = date.format(dateFormatter);
        String url = baseUrl + "day?date=" + dateStr;
        log.info("调用节假日API获取{}日数据，URL: {}", dateStr, url);

        Request request = new Request.Builder()
                .url(url)
                .get()
                .build();

        try (Response response = httpClient.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                throw new RuntimeException("节假日API调用失败，状态码: " + response.code());
            }

            String responseBody = response.body().string();
            return objectMapper.readValue(responseBody, HolidayApiResponse.class);
        }
    }
}