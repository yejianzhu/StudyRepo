package com.sky.service.impl;

import com.sky.entity.Orders;
import com.sky.mapper.OrderMapper;
import com.sky.service.OrderService;
import com.sky.service.ReportService;
import com.sky.vo.TurnoverReportVO;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;

@Service
public class ReportServiceImpl implements ReportService {
    @Autowired
    private OrderMapper orderMapper;

    /**
     * 营业额统计
     *
     * @param begin
     * @param end
     * @return
     */
    @Override
    public TurnoverReportVO getTurnoverStatistics(LocalDate begin, LocalDate end) {
        //这个集合存放从begin到end范围内的每天的日期
        List<LocalDate> dateList = new ArrayList<>();
        dateList.add(begin);
        while (!begin.isEqual(end)) {
            begin = begin.plusDays(1);
            dateList.add(begin);
        }
        //g工具类是org.apache.commons.lang3包下的,别导错了
        //将List集合的所有元素以字符串的形式拼接,并以逗号分隔
        String dateString = StringUtils.join(dateList, ",");

        //存放每天的营业额
        List<Double> turnoverList = new ArrayList<>();
        for (LocalDate date : dateList) {
            //查询对应日期的营业额数据:每日已完成的订单金额
            //LocalDateTime的of方法:将第一个参数LocalDate和第二个参数LocalTime拼接起来形成LocalDateTime类型
            LocalDateTime minDateTime = LocalDateTime.of(date, LocalTime.MIN);//根据LocalDate类型获取当天的最小LocalDateTime类型
            LocalDateTime maxDateTime = LocalDateTime.of(date, LocalTime.MAX);//根据LocalDate类型获取当天的最大LocalDateTime类型

            Map<String, Object> map = new HashMap<>();
            map.put("begin", minDateTime);
            map.put("end", maxDateTime);
            map.put("status", Orders.COMPLETED);
            Double turnover = orderMapper.sumByMap(map);
            turnover = (turnover == null ? 0.0 : turnover);//如果当天没有订单,则turnover的值为null,将其改为0.0
            turnoverList.add(turnover);
        }
        String turnover = StringUtils.join(turnoverList, ",");
        return TurnoverReportVO.builder()
                .dateList(dateString)
                .turnoverList(turnover)
                .build();
    }
}
