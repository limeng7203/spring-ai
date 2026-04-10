package com.ai.enterprise.util;

/**
 * 模拟业务系统中的天气查询函数。
 */
public final class WeatherFunctionUtil {

    private WeatherFunctionUtil() {
    }

    public static String queryWeather(String city) {
        if (city == null || city.isBlank()) {
            city = "北京";
        }
        return city + "：多云，22~30℃，东北风3级，适合户外活动。";
    }
}
