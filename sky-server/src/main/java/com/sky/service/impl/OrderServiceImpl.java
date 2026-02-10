package com.sky.service.impl;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.github.pagehelper.Page;
import com.github.pagehelper.PageHelper;
import com.sky.constant.MessageConstant;
import com.sky.context.BaseContext;
import com.sky.dto.*;
import com.sky.entity.*;
import com.sky.exception.AddressBookBusinessException;
import com.sky.exception.OrderBusinessException;
import com.sky.exception.ShoppingCartBusinessException;
import com.sky.mapper.*;
import com.sky.result.PageResult;
import com.sky.service.OrderService;
import com.sky.utils.WeChatPayUtil;
import com.sky.vo.OrderPaymentVO;
import com.sky.vo.OrderStatisticsVO;
import com.sky.vo.OrderSubmitVO;
import com.sky.vo.OrderVO;
import com.sky.websocket.WebSocketServer;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.weaver.ast.Or;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
public class OrderServiceImpl implements OrderService {
    @Autowired
    private OrderMapper orderMapper;
    @Autowired
    private OrderDetailMapper orderDetailMapper;
    @Autowired
    private AddressBookMapper addressBookMapper;
    @Autowired
    private ShoppingCartMapper shoppingCartMapper;
    @Autowired
    private WeChatPayUtil weChatPayUtil;
    @Autowired
    private UserMapper userMapper;
    @Autowired
    private WebSocketServer webSocketServer;

    /**
     * 用户下单
     *
     * @param ordersSubmitDTO
     * @return
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrderSubmitVO submitOrder(OrdersSubmitDTO ordersSubmitDTO) {
        //处理业务异常(地址簿为空,购物车数据为空)
        AddressBook addressBook = addressBookMapper.getAddressBookById(ordersSubmitDTO.getAddressBookId());
        if (addressBook == null) {
            throw new AddressBookBusinessException(MessageConstant.ADDRESS_BOOK_IS_NULL);
        }
        ShoppingCart shoppingCart = new ShoppingCart();
        shoppingCart.setUserId(BaseContext.getCurrentId());
        List<ShoppingCart> shoppingCartList = shoppingCartMapper.selectShoppingCartList(shoppingCart);
        if (shoppingCartList == null || shoppingCartList.isEmpty()) {
            throw new ShoppingCartBusinessException(MessageConstant.SHOPPING_CART_IS_NULL);
        }
        //向订单表插入1条数据
        Orders orders = new Orders();
        BeanUtils.copyProperties(ordersSubmitDTO, orders);//对象属性拷贝
        orders.setOrderTime(LocalDateTime.now());//下单时间
        orders.setPayStatus(Orders.UN_PAID);//支付状态,未支付
        orders.setStatus(Orders.PENDING_PAYMENT);//订单状态,待付款
        orders.setNumber(String.valueOf(System.currentTimeMillis()));//订单号,时间戳
        orders.setPhone(addressBook.getPhone());//用户手机号
        orders.setConsignee(addressBook.getConsignee());//收货人
        orders.setUserId(BaseContext.getCurrentId());//订单属于那个用户
        orders.setAddress(addressBook.getDetail());//设置订单地址
        orders.setUserName(addressBook.getConsignee());//设置收货人
        //插入订单,需要主键返回
        orderMapper.insert(orders);
        //向订单明细表插入n条数据
        List<OrderDetail> orderDetailList = new ArrayList<>();
        for (ShoppingCart cart : shoppingCartList) {
            OrderDetail orderDetail = new OrderDetail();//订单明细
            BeanUtils.copyProperties(cart, orderDetail);//对象属性拷贝
            orderDetail.setOrderId(orders.getId());//设置当前订单明细关联的对象
            orderDetailList.add(orderDetail);
        }
        orderDetailMapper.insertBatch(orderDetailList);
        //清空购物车
        shoppingCartMapper.cleanShoppingCartByUserId(BaseContext.getCurrentId());
        //封装VO返回结果
        return OrderSubmitVO.builder()
                .id(orders.getId())
                .orderTime(orders.getOrderTime())
                .orderNumber(orders.getNumber())
                .orderAmount(orders.getAmount())
                .build();
    }


    /**
     * 订单支付
     *
     * @param ordersPaymentDTO
     * @return
     */
    public OrderPaymentVO payment(OrdersPaymentDTO ordersPaymentDTO) throws Exception {
        // 当前登录用户id
        Long userId = BaseContext.getCurrentId();
        User user = userMapper.getById(userId);

        //调用微信支付接口，生成预支付交易单
//        JSONObject jsonObject = weChatPayUtil.pay(
//                ordersPaymentDTO.getOrderNumber(), //商户订单号
//                new BigDecimal(0.01), //支付金额，单位 元
//                "苍穹外卖订单", //商品描述
//                user.getOpenid() //微信用户的openid
//        );
//
//        if (jsonObject.getString("code") != null && jsonObject.getString("code").equals("ORDERPAID")) {
//            throw new OrderBusinessException("该订单已支付");
//        }
//        OrderPaymentVO vo = jsonObject.toJavaObject(OrderPaymentVO.class);
//        vo.setPackageStr(jsonObject.getString("package"));

        /// /模拟微信支付
        JSONObject jsonObject = new JSONObject();
        jsonObject.put("code", "ORDERPAID");
        OrderPaymentVO vo = jsonObject.toJavaObject(OrderPaymentVO.class);
        vo.setPackageStr(jsonObject.getString("package"));

        //为替代微信支付成功后的数据库订单状态更新，多定义一个方法进行修改
        Integer OrderPaidStatus = Orders.PAID; //支付状态，已支付
        Integer OrderStatus = Orders.TO_BE_CONFIRMED;  //订单状态，待接单

        //发现没有将支付时间 check_out属性赋值，所以在这里更新
        LocalDateTime check_out_time = LocalDateTime.now();

        //获取订单号码
        String orderNumber = ordersPaymentDTO.getOrderNumber();

        log.info("调用updateStatus，用于替换微信支付更新数据库状态的问题");
        orderMapper.updateStatus(OrderStatus, OrderPaidStatus, check_out_time, orderNumber);

        /// ///////////////////////////////////////////////////////////////
        //通过websocket向客户端浏览器推送消息type orderId content
        Orders orders = orderMapper.getByNumber(orderNumber);//这里调用这个方法是为了获取订单号,因为支付成功回调方法无法调用,所以这个段代码写在payment方法里,但payment方法没有orderId,这里获取一下,黑马的代码是没有调用这个方法的
        Map<String, Object> map = new HashMap<>();
        map.put("type", 1);//1表示来单提醒,2表示用户催单
        map.put("orderId", orders.getId());//订单id
        map.put("content", "订单号: " + orderNumber);//订单号content
        String json = JSON.toJSONString(map);
        webSocketServer.sendToAllClient(json);
        /// //////////////////////////////////////////////////////////////////
        return vo;
    }

    /**
     * 支付成功，修改订单状态
     *
     * @param outTradeNo
     */
    public void paySuccess(String outTradeNo) {

        // 根据订单号查询订单
        Orders ordersDB = orderMapper.getByNumber(outTradeNo);

        // 根据订单id更新订单的状态、支付方式、支付状态、结账时间
        Orders orders = Orders.builder()
                .id(ordersDB.getId())
                .status(Orders.TO_BE_CONFIRMED)
                .payStatus(Orders.PAID)
                .checkoutTime(LocalDateTime.now())
                .build();

        orderMapper.update(orders);
    }

    /**
     * 用户历史订单查询(用户端分页查询)
     *
     * @param ordersPageQueryDTO
     * @return
     */
    @Override
    public PageResult getHistoryOrders(OrdersPageQueryDTO ordersPageQueryDTO) {
        //设置相关属性
        ordersPageQueryDTO.setUserId(BaseContext.getCurrentId());
        //开始分页
        PageHelper.startPage(ordersPageQueryDTO.getPage(), ordersPageQueryDTO.getPageSize());
        //开始分页查询历史订单
        Page<Orders> ordersList = orderMapper.pageOrder(ordersPageQueryDTO);
        List<OrderVO> orderVOList = new ArrayList<>();//封装返回的历史订单信息
        //如果订单不为空,查询订单详细
        if (ordersList != null && !ordersList.isEmpty()) {
            List<OrderDetail> orderDetailList;//封装订单明细
            for (Orders orders : ordersList) {
                //查询出一个订单对应的订单明细
                orderDetailList = orderDetailMapper.getOrderDetailByOrderId(orders.getId());
                OrderVO orderVO = new OrderVO();
                BeanUtils.copyProperties(orders, orderVO);//对象属性拷贝
                orderVO.setOrderDetailList(orderDetailList);//将订单明细封装进vo对象
                orderVOList.add(orderVO);
            }
        }
        return new PageResult(ordersList.getTotal(), orderVOList);
    }

    /**
     * 查询订单详细
     *
     * @param id
     * @return
     */
    @Override
    public OrderVO getOrderDetailById(Long id) {
        //根据id查询订单
        Orders orders = orderMapper.getOrderById(id);
        //根据id查询订单详细
        List<OrderDetail> orderDetailList = orderDetailMapper.getOrderDetailByOrderId(id);

        //封装并返回
        OrderVO orderVO = new OrderVO();
        BeanUtils.copyProperties(orders, orderVO);
        orderVO.setOrderDetailList(orderDetailList);
        return orderVO;
    }

    /**
     * 取消订单,这个接口挺复杂的
     * 订单状态 1待付款 2待接单 3已接单 4派送中 5已完成 6已取消
     * 待付款和待接单状态下,用户可直接取消订单
     * 在待接单状态取消订单,需要给用户退款
     * 已接单状态下,用户取消订单需电话沟通商家(由商家取消订单)
     * 派送状态下,用户取消订单需电话沟通商家(由商家取消订单)
     * 取消订单后需要将订单状态修改为"已取消"
     *
     * @param id
     */
    @Override
    public void cancelOrder(Long id) {
        //根据id查询订单
        Orders orders = orderMapper.getOrderById(id);
        //判断订单是否存在
        if (orders == null) {
            //订单不存在
            throw new OrderBusinessException(MessageConstant.ORDER_NOT_FOUND);
        }
        //判断订单状态,决定对订单的操作
        if (orders.getStatus() > 2) {
            //订单状态并非待付款和待接单,用户不可直接取消,需要打电话与商家沟通,由商家取消订单
            throw new OrderBusinessException(MessageConstant.ORDER_STATUS_ERROR);
        }
        //如果订单状态为待接单,取消订单,需要退款给用户
        if (orders.getStatus().equals(Orders.TO_BE_CONFIRMED)) {
//            //调用微信支付退款接口
//            weChatPayUtil.refund(
//                    ordersDB.getNumber(), //商户订单号
//                    ordersDB.getNumber(), //商户退款单号
//                    new BigDecimal(0.01),//退款金额，单位 元
//                    new BigDecimal(0.01));//原订单金额

            //支付状态修改为 退款
            orders.setPayStatus(Orders.REFUND);
        }
        //更新订单状态,取消原因,取消时间
        orders.setStatus(Orders.CANCELLED);
        orders.setCancelReason("用户取消");
        orders.setCancelTime(LocalDateTime.now());
        orderMapper.update(orders);
    }

    /**
     * 再来一单
     *
     * @param id
     */
    @Override
    public void repetition(Long id) {
        //根据订单id查询订单明细
        List<OrderDetail> orderDetailList = orderDetailMapper.getOrderDetailByOrderId(id);
        //封装再插入购物车表
        if (orderDetailList != null && !orderDetailList.isEmpty()) {
            List<ShoppingCart> shoppingCartList = new ArrayList<>();
            for (OrderDetail orderDetail : orderDetailList) {
                ShoppingCart shoppingCart = new ShoppingCart();
                BeanUtils.copyProperties(orderDetail, shoppingCart);//对象属性拷贝
                shoppingCart.setUserId(BaseContext.getCurrentId());
                shoppingCart.setCreateTime(LocalDateTime.now());
                shoppingCartList.add(shoppingCart);
            }
            shoppingCartMapper.insert(shoppingCartList);
        } else {
            //订单不存在
            throw new OrderBusinessException(MessageConstant.ORDER_NOT_FOUND);
        }
    }

    /**
     * 管理端订单分页查询
     *
     * @param ordersPageQueryDTO
     * @return
     */
    @Override
    public PageResult PageOrder(OrdersPageQueryDTO ordersPageQueryDTO) {
        //开始分页
        PageHelper.startPage(ordersPageQueryDTO.getPage(), ordersPageQueryDTO.getPageSize());
        //开始分页查询历史订单
        Page<Orders> ordersList = orderMapper.pageOrder(ordersPageQueryDTO);
        List<OrderVO> orderVOList = new ArrayList<>();//封装返回的历史订单信息
        //如果订单不为空,查询订单详细
        if (ordersList != null && !ordersList.isEmpty()) {
            List<OrderDetail> orderDetailList;//封装订单明细
            for (Orders orders : ordersList) {
                //查询出一个订单对应的订单明细
                orderDetailList = orderDetailMapper.getOrderDetailByOrderId(orders.getId());
                StringBuilder stringBuilder = new StringBuilder();
                for (OrderDetail orderDetail : orderDetailList) {
                    stringBuilder.append(orderDetail.getName()).append("*").append(orderDetail.getNumber()).append(";");
                }
                OrderVO orderVO = new OrderVO();
                BeanUtils.copyProperties(orders, orderVO);//对象属性拷贝
                orderVO.setOrderDishes(stringBuilder.toString());//菜品描述
                orderVOList.add(orderVO);
            }
        }
        return new PageResult(ordersList.getTotal(), orderVOList);
    }

    /**
     * 统计各个状态的订单数量
     *
     * @return
     */
    @Override
    public OrderStatisticsVO statistics() {
        OrderStatisticsVO orderStatisticsVO = new OrderStatisticsVO();
        //统计待接单的订单数
        orderStatisticsVO.setToBeConfirmed(orderMapper.statistics(Orders.TO_BE_CONFIRMED));
        //统计已接单的订单数
        orderStatisticsVO.setConfirmed(orderMapper.statistics(Orders.CONFIRMED));
        //统计派送中的订单数
        orderStatisticsVO.setDeliveryInProgress(orderMapper.statistics(Orders.DELIVERY_IN_PROGRESS));
        return orderStatisticsVO;
    }

    /**
     * 商家接单
     *
     * @param ordersConfirmDTO
     */
    @Override
    public void confirm(OrdersConfirmDTO ordersConfirmDTO) {
        //设置订单状态为3已接单
        Orders orders = Orders.builder()
                .id(ordersConfirmDTO.getId())
                .status(Orders.CONFIRMED)
                .build();
        //修改订单状态
        orderMapper.update(orders);
    }

    /**
     * 商家拒单
     *
     * @param ordersRejectionDTO
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void rejection(OrdersRejectionDTO ordersRejectionDTO) {
        //首先根据订单id查询出订单
        Orders ordersDB = orderMapper.getOrderById(ordersRejectionDTO.getId());
        if (ordersDB == null) {
            throw new OrderBusinessException(MessageConstant.ORDER_NOT_FOUND);
        }
        //判断订单状态是否处于待接单状态,如果不是,抛出异常
        if (!ordersDB.getStatus().equals(Orders.TO_BE_CONFIRMED)) {
            throw new OrderBusinessException(MessageConstant.ORDER_STATUS_ERROR);
        }
        Orders orders = new Orders();
        //给用户退款,判断订单支付状态,如果处于已支付状态,则退款,并改成已退款状态
        if (ordersDB.getPayStatus().equals(Orders.PAID)) {
            //调用微信支付退款接口
//        weChatPayUtil.refund(
//                ordersDB.getNumber(), //商户订单号
//                ordersDB.getNumber(), //商户退款单号
//                new BigDecimal(0.01),//退款金额，单位 元
//                new BigDecimal(0.01));//原订单金额
            orders.setPayStatus(Orders.REFUND);//如果处于已支付状态,则退款,并改成已退款状态
        }

        //修改订单状态为6已取消
        orders.setId(ordersRejectionDTO.getId());//订单id
        orders.setStatus(Orders.CANCELLED);//设置订单状态为已取消
        orders.setRejectionReason(ordersRejectionDTO.getRejectionReason());//设置拒单理由
        orders.setCancelTime(LocalDateTime.now());//设置拒单时间
        orderMapper.update(orders);
    }

    /**
     * 商家取消订单
     *
     * @param ordersCancelDTO
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cancel(OrdersCancelDTO ordersCancelDTO) {
        //根据订单id查询出订单信息
        Orders orderDB = orderMapper.getOrderById(ordersCancelDTO.getId());
        if (orderDB == null) {
            throw new OrderBusinessException(MessageConstant.ORDER_NOT_FOUND);
        }
        //如果订单状态不处于待付款,带派送和派送中,抛出异常
        Integer status = orderDB.getStatus();
        if (status.equals(Orders.TO_BE_CONFIRMED) || status.equals(Orders.COMPLETED) || status.equals(Orders.CANCELLED)) {
            throw new OrderBusinessException(MessageConstant.ORDER_STATUS_ERROR);
        }
        Orders orders = new Orders();
        //判断订单支付状态,如果处于已支付状态需要退款,并设置订单已退款支付状态
        if (orderDB.getPayStatus().equals(Orders.PAID)) {
            //调用微信支付退款接口
//        weChatPayUtil.refund(
//                orderDB.getNumber(), //商户订单号
//                orderDB.getNumber(), //商户退款单号
//                new BigDecimal(0.01),//退款金额，单位 元
//                new BigDecimal(0.01));//原订单金额
//        }
            orders.setPayStatus(Orders.REFUND);//订单支付状态处于已支付状态,需要修改为已退款状态
        }
        //判断订单状态,如果可取消订单看,修改订单状态
        orders.setId(ordersCancelDTO.getId());
        orders.setStatus(Orders.CANCELLED);
        orders.setCancelTime(LocalDateTime.now());
        orders.setCancelReason(ordersCancelDTO.getCancelReason());
        orderMapper.update(orders);
    }

    /**
     * 派送订单
     *
     * @param id
     */
    @Override
    public void delivery(Long id) {
        //根据订单id查询出订单信息
        Orders orderDB = orderMapper.getOrderById(id);
        if (orderDB == null) {
            throw new OrderBusinessException(MessageConstant.ORDER_NOT_FOUND);
        }
        //判断订单状态,只有待派送的订单才能转变为派送中的订单
        if (!orderDB.getStatus().equals(Orders.CONFIRMED)) {
            throw new OrderBusinessException(MessageConstant.ORDER_STATUS_ERROR);
        }
        //修改订单信息
        Orders orders = new Orders();
        orders.setId(id);
        orders.setStatus(Orders.DELIVERY_IN_PROGRESS);
        orderMapper.update(orders);
    }

    /**
     * 完成订单
     *
     * @param id
     */
    @Override
    public void complete(Long id) {
        //根据订单id查询订单信息
        Orders orderDB = orderMapper.getOrderById(id);
        if (orderDB == null) {
            throw new OrderBusinessException(MessageConstant.ORDER_NOT_FOUND);
        }
        //判断订单状态,只有处于派送中的订单才能变成已完成状态
        if (!orderDB.getStatus().equals(Orders.DELIVERY_IN_PROGRESS)) {
            throw new OrderBusinessException(MessageConstant.ORDER_STATUS_ERROR);
        }
        //修改订单信息
        Orders orders = new Orders();
        orders.setId(id);
        orders.setStatus(Orders.COMPLETED);
        orders.setDeliveryTime(LocalDateTime.now());
        orderMapper.update(orders);
    }

    /**
     * reminder
     *
     * @param id
     */
    @Override
    public void reminder(Long id) {
        //根据订单id查询订单
        Orders orderDB = orderMapper.getOrderById(id);
        if (orderDB == null) {
            throw new OrderBusinessException(MessageConstant.ORDER_NOT_FOUND);
        }

        //通过WebSocket向客户端浏览器推送消息
        Map<String, Object> map = new HashMap<>();
        map.put("type", 2);
        map.put("orderId", id);
        map.put("content", "订单号: " + orderDB.getNumber());
        String json = JSON.toJSONString(map);
        webSocketServer.sendToAllClient(json);
    }
}
