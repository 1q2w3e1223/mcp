package com.mcp.agent.tool.impl;

import com.mcp.agent.tool.AbstractAgentTool;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * 天气查询工具
 * 注意：这只是一个示例工具，返回模拟数据
 */
@Component
public class WeatherTool extends AbstractAgentTool {

    @Override
    public String getName() {
        return "weather";
    }

    @Override
    public String getDescription() {
        return "查询指定城市的天气情况，目前支持主要城市的天气查询";
    }

    @Override
    public String getParameterSchema() {
        return "{\n" +
               "  \"type\": \"object\",\n" +
               "  \"properties\": {\n" +
               "    \"city\": {\n" +
               "      \"type\": \"string\",\n" +
               "      \"description\": \"城市名称，如北京、上海等\"\n" +
               "    },\n" +
               "    \"date\": {\n" +
               "      \"type\": \"string\",\n" +
               "      \"description\": \"查询日期，格式为yyyy-MM-dd，默认为当天\"\n" +
               "    }\n" +
               "  },\n" +
               "  \"required\": [\"city\"]\n" +
               "}";
    }

    @Override
    protected boolean validateParameters(Map<String, Object> parameters) {
        if (!super.validateParameters(parameters)) {
            return false;
        }
        
        // 检查必须参数
        return parameters.containsKey("city");
    }

    @Override
    protected Object doExecute(Map<String, Object> parameters) {
        String city = (String) parameters.get("city");
        String date = (String) parameters.getOrDefault("date", "today");
        
        // 这里应该是调用真实的天气API，这里只是模拟返回数据
        Map<String, Object> weatherData = getSimulatedWeatherData(city, date);
        
        return buildSuccessResponse(weatherData);
    }
    
    /**
     * 获取模拟的天气数据
     */
    private Map<String, Object> getSimulatedWeatherData(String city, String date) {
        Map<String, Object> weatherData = new HashMap<>();
        weatherData.put("city", city);
        weatherData.put("date", date);
        
        // 根据城市返回不同的模拟天气
        switch (city.toLowerCase()) {
            case "北京":
                weatherData.put("weather", "晴");
                weatherData.put("temperature", "25°C");
                weatherData.put("humidity", "40%");
                weatherData.put("wind", "东北风3级");
                break;
            case "上海":
                weatherData.put("weather", "多云");
                weatherData.put("temperature", "28°C");
                weatherData.put("humidity", "65%");
                weatherData.put("wind", "东风2级");
                break;
            case "广州":
                weatherData.put("weather", "雷阵雨");
                weatherData.put("temperature", "32°C");
                weatherData.put("humidity", "80%");
                weatherData.put("wind", "南风4级");
                break;
            case "深圳":
                weatherData.put("weather", "阵雨");
                weatherData.put("temperature", "30°C");
                weatherData.put("humidity", "75%");
                weatherData.put("wind", "南风3级");
                break;
            default:
                weatherData.put("weather", "未知");
                weatherData.put("temperature", "未知");
                weatherData.put("humidity", "未知");
                weatherData.put("wind", "未知");
        }
        
        return weatherData;
    }
}

