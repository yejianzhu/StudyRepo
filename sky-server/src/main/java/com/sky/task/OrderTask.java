package com.sky.task;

import com.sky.entity.Orders;
import com.sky.mapper.OrderMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

@Component
@Slf4j
public class OrderTask {

    @Autowired
    private OrderMapper orderMapper;

    /**
     * 处理超时订单
     */
    @Scheduled(cron = "0 * * * * ?")//每月每天每时每分的第0秒
    public void processTimeOutOrder() {
        log.info("定时处理超时订单:{}", LocalDateTime.now());
        //规定订单超时15分钟未付款,自动取消
        //如果当前时间减去15分钟后,大于下单时间,则说明订单超时
        LocalDateTime time = LocalDateTime.now().plusMinutes(-15);
        List<Orders> ordersList = orderMapper.getOrdersByStatusAndOrderTimeLT(Orders.PENDING_PAYMENT, time);
        //修改每个超时订单的信息,比如订单状态,取消理由,取消时间等
        if (ordersList != null && !ordersList.isEmpty()) {
            for (Orders order : ordersList) {
                order.setStatus(Orders.CANCELLED);//已取消
                order.setCancelReason("订单超时,自动取消");//取消原因
                order.setCancelTime(LocalDateTime.now());//取消时间
                orderMapper.update(order);
            }
        }
    }

    /**
     * 处理一致处于派送中的订单
     */
//    @Scheduled(cron = "0 0 1 * * ?")//每天凌晨1点触发一次
    @Scheduled(cron = "5 * * * * ?")
    public void processDeliveryOrder() {
        log.info("处理一致处于派送中的订单:{}", LocalDateTime.now());
        LocalDateTime time = LocalDateTime.now().plusMinutes(-60);
        List<Orders> ordersList = orderMapper.getOrdersByStatusAndOrderTimeLT(Orders.DELIVERY_IN_PROGRESS, time);
        //修改每个超时订单的信息,比如订单状态,取消理由,取消时间等
        if (ordersList != null && !ordersList.isEmpty()) {
            for (Orders order : ordersList) {
                order.setStatus(Orders.COMPLETED);//已完成
                orderMapper.update(order);
            }
        }
    }
}


