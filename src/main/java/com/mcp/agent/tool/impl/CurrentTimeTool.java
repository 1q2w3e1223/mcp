package com.mcp.agent.tool.impl;

import com.mcp.agent.tool.AbstractAgentTool;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;

/**
 * 当前时间工具
 */
@Component
public class CurrentTimeTool extends AbstractAgentTool {

    @Override
    public String getName() {
        return "current_time";
    }

    @Override
    public String getDescription() {
        return "获取当前的日期和时间信息";
    }

    @Override
    public String getParameterSchema() {
        return "{\n" +
               "  \"type\": \"object\",\n" +
               "  \"properties\": {\n" +
               "    \"timezone\": {\n" +
               "      \"type\": \"string\",\n" +
               "      \"description\": \"时区，如'Asia/Shanghai'、'America/New_York'，默认为系统时区\"\n" +
               "    },\n" +
               "    \"format\": {\n" +
               "      \"type\": \"string\",\n" +
               "      \"description\": \"日期格式，如'yyyy-MM-dd HH:mm:ss'，默认为完整格式\"\n" +
               "    }\n" +
               "  }\n" +
               "}";
    }

    @Override
    protected Object doExecute(Map<String, Object> parameters) throws Exception {
        // 获取参数
        String timezoneId = (String) parameters.getOrDefault("timezone", ZoneId.systemDefault().getId());
        String format = (String) parameters.getOrDefault("format", "yyyy-MM-dd HH:mm:ss");
        
        try {
            // 获取指定时区的当前时间
            ZoneId zoneId = ZoneId.of(timezoneId);
            LocalDateTime now = LocalDateTime.now(zoneId);
            
            // 格式化时间
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern(format);
            String formattedDateTime = now.format(formatter);
            
            // 构建返回数据
            Map<String, Object> result = new HashMap<>();
            result.put("datetime", formattedDateTime);
            result.put("timezone", timezoneId);
            result.put("timestamp", now.atZone(zoneId).toEpochSecond());
            
            return buildSuccessResponse(result);
        } catch (Exception e) {
            return buildErrorResponse("获取时间失败：" + e.getMessage());
        }
    }
}

