package com.sky.service.impl;

import com.sky.dto.GoodsSalesDTO;
import com.sky.entity.Orders;
import com.sky.mapper.OrderMapper;
import com.sky.mapper.UserMapper;
import com.sky.service.ReportService;
import com.sky.service.WorkspaceService;
import com.sky.vo.*;
import org.apache.commons.lang3.StringUtils;
import org.apache.poi.xssf.usermodel.XSSFRow;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.servlet.ServletOutputStream;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class ReportServiceImpl implements ReportService {
    @Autowired
    private OrderMapper orderMapper;
    @Autowired
    private UserMapper userMapper;
    @Autowired
    private WorkspaceService workspaceService;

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
        //工具类是org.apache.commons.lang3包下的,别导错了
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

    /**
     * 用户数据统计
     *
     * @param begin
     * @param end
     * @return
     */
    @Override
    public UserReportVO getUserStatistics(LocalDate begin, LocalDate end) {
        //这个集合存放从begin到end范围内的每天的日期
        List<LocalDate> dateList = new ArrayList<>();
        dateList.add(begin);
        while (!begin.isEqual(end)) {
            begin = begin.plusDays(1);
            dateList.add(begin);
        }
        //工具类是org.apache.commons.lang3包下的,别导错了
        //将List集合的所有元素以字符串的形式拼接,并以逗号分隔
        String dateString = StringUtils.join(dateList, ",");


        //存放每天的新增用户数量
        List<Integer> newUserList = new ArrayList<>();
        //存放每天的总用户数量
        List<Integer> totalUserList = new ArrayList<>();
        for (LocalDate date : dateList) {
            LocalDateTime minDateTime = LocalDateTime.of(date, LocalTime.MIN);
            LocalDateTime maxDateTime = LocalDateTime.of(date, LocalTime.MAX);
            Map<String, Object> map = new HashMap<>();
            map.put("end", maxDateTime);
            //总用户数量
            Integer totalUser = userMapper.countByMap(map);
            map.put("begin", minDateTime);
            //新增用户数量
            Integer newUser = userMapper.countByMap(map);
            //处理总用户数量和新增用户数量为空的情况
            totalUser = totalUser == null ? 0 : totalUser;
            newUser = newUser == null ? 0 : newUser;
            totalUserList.add(totalUser);
            newUserList.add(newUser);
        }
        String totalUser = StringUtils.join(totalUserList, ",");
        String newUser = StringUtils.join(newUserList, ",");
        return UserReportVO.builder()
                .dateList(dateString)
                .totalUserList(totalUser)
                .newUserList(newUser)
                .build();
    }

    /**
     * 订单统计
     *
     * @param begin
     * @param end
     * @return
     */
    @Override
    public OrderReportVO getOrdersStatistics(LocalDate begin, LocalDate end) {
        //这个集合存放从begin到end范围内的每天的日期
        List<LocalDate> dateList = new ArrayList<>();
        dateList.add(begin);
        while (!begin.isEqual(end)) {
            begin = begin.plusDays(1);
            dateList.add(begin);
        }
        //工具类是org.apache.commons.lang3包下的,别导错了
        //将List集合的所有元素以字符串的形式拼接,并以逗号分隔
        String dateString = StringUtils.join(dateList, ",");

        //每天订单总数集合
        List<Integer> orderCountList = new ArrayList<>();
        //每天订单完成数集合
        List<Integer> validOrderCountList = new ArrayList<>();
        //指定日期内的订单总数
        Integer totalOrderCount = 0;
        //指定日期内的有效订单数
        Integer validOrderCount = 0;
        //订单有效率
        Double orderCompletionRate = 0.0;
        for (LocalDate date : dateList) {
            LocalDateTime minDateTime = LocalDateTime.of(date, LocalTime.MIN);
            LocalDateTime maxDateTime = LocalDateTime.of(date, LocalTime.MAX);
            Map<String, Object> map = new HashMap<>();
            map.put("begin", minDateTime);
            map.put("end", maxDateTime);
            //查询每一天的订单总数 select count(id) from orders where order_time &gt; ? and order_time &gl; ?
            Integer totalOrdersNum = orderMapper.countOrdersByMap(map);
            //查询每一天的有效订单 select count(id) from orders where order_time &gt; ? and order_time &gl; ? and status = ?
            map.put("status", Orders.COMPLETED);
            Integer completedOrdersNum = orderMapper.countOrdersByMap(map);
            //排除某天有效订单数和订单总数为0的情况
            totalOrdersNum = (totalOrdersNum == null ? 0 : totalOrdersNum);
            completedOrdersNum = (completedOrdersNum == null ? 0 : completedOrdersNum);
            orderCountList.add(totalOrdersNum);
            validOrderCountList.add(completedOrdersNum);
            totalOrderCount += totalOrdersNum;
            validOrderCount += completedOrdersNum;
        }

        String orderCountString = StringUtils.join(orderCountList, ",");
        String validOrderCountString = StringUtils.join(validOrderCountList, ",");
        //分母不能为0
        if (totalOrderCount != 0) {
            orderCompletionRate = validOrderCount.doubleValue() / totalOrderCount;

        }
        return OrderReportVO.builder()
                .dateList(dateString)
                .validOrderCountList(validOrderCountString)
                .orderCountList(orderCountString)
                .validOrderCount(validOrderCount)
                .totalOrderCount(totalOrderCount)
                .orderCompletionRate(orderCompletionRate)
                .build();
    }

    /**
     * 销量排名top10
     *
     * @param begin
     * @param end
     * @return
     */
    @Override
    public SalesTop10ReportVO getTop10Statistics(LocalDate begin, LocalDate end) {
        LocalDateTime minDateTime = LocalDateTime.of(begin, LocalTime.MIN);
        LocalDateTime maxDateTime = LocalDateTime.of(end, LocalTime.MAX);
        List<GoodsSalesDTO> goodsSalesDTOList = orderMapper.getSalesTop10(minDateTime, maxDateTime);

        List<String> names = goodsSalesDTOList.stream().map(GoodsSalesDTO::getName).collect(Collectors.toList());
        String nameString = StringUtils.join(names, ",");
        List<Integer> numbers = goodsSalesDTOList.stream().map(GoodsSalesDTO::getNumber).collect(Collectors.toList());
        String numberString = StringUtils.join(numbers, ",");
        return SalesTop10ReportVO.builder()
                .nameList(nameString)
                .numberList(numberString)
                .build();
    }

    /**
     * 导出报表
     *
     * @param response
     */
    @Override
    public void exportBusinessData(HttpServletResponse response) {
        LocalDate dateBegin = LocalDate.now().minusDays(30);
        LocalDate dateEnd = LocalDate.now().plusDays(1);
        //查询数据库,获取营业数据
        BusinessDataVO businessDataVO = workspaceService.getBusinessData(LocalDateTime.of(dateBegin, LocalTime.MIN), LocalDateTime.of(dateEnd, LocalTime.MAX));
        //通过POI将数据写入到excel文件中
        //获得类对象,再获得类加载器,再通过类路径获取资源
        InputStream in = this.getClass().getClassLoader().getResourceAsStream("template/excelBook.xlsx");
        try {
            XSSFWorkbook excel = new XSSFWorkbook(in);
            //填充概览数据数据
            XSSFSheet sheet = excel.getSheet("Sheet1");
            sheet.getRow(1).getCell(1).setCellValue("时间: " + dateBegin + "至" + dateEnd);

            XSSFRow row = sheet.getRow(3);
            row.getCell(2).setCellValue(businessDataVO.getTurnover());
            row.getCell(4).setCellValue(businessDataVO.getOrderCompletionRate());
            row.getCell(6).setCellValue(businessDataVO.getNewUsers());
            row = sheet.getRow(4);
            row.getCell(2).setCellValue(businessDataVO.getValidOrderCount());
            row.getCell(4).setCellValue(businessDataVO.getUnitPrice());

            //填充明细数据
            for (int i = 0; i < 30; i++) {
                LocalDate date = dateBegin.plusDays(i);//开始日期
                BusinessDataVO businessData = workspaceService.getBusinessData(LocalDateTime.of(date, LocalTime.MIN), LocalDateTime.of(date, LocalTime.MAX));
                //获得某一行
                row = sheet.getRow(7 + i);
                row.getCell(1).setCellValue(date.toString());
                row.getCell(2).setCellValue(businessData.getTurnover());
                row.getCell(3).setCellValue(businessData.getValidOrderCount());
                row.getCell(4).setCellValue(businessData.getOrderCompletionRate());
                row.getCell(5).setCellValue(businessData.getUnitPrice());
                row.getCell(6).setCellValue(businessData.getNewUsers());
            }

            //通过输出流将excel文件下载到客户端
            ServletOutputStream outputStream = response.getOutputStream();
            excel.write(outputStream);

            //关闭资源
            outputStream.close();
            excel.close();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

}
