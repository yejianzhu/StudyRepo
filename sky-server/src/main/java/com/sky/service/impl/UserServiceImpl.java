package com.sky.service.impl;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.sky.constant.MessageConstant;
import com.sky.dto.UserLoginDTO;
import com.sky.entity.User;
import com.sky.exception.LoginFailedException;
import com.sky.mapper.UserMapper;
import com.sky.properties.WeChatProperties;
import com.sky.service.UserService;
import com.sky.utils.HttpClientUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Service
@Slf4j
public class UserServiceImpl implements UserService {
    //微信服务器接口地址
    public static final String WX_LOGIN = "https://api.weixin.qq.com/sns/jscode2session";
    //依赖注入微信配置属性类
    @Autowired
    private WeChatProperties weChatProperties;
    @Autowired
    private UserMapper userMapper;

    /**
     * 实现微信用户登录
     *
     * @param userLoginDTO
     * @return
     */
    @Override
    public User wxLogin(UserLoginDTO userLoginDTO) {
        //调用微信接口服务(使用HttpClient),获取当前微信用户的openid
        String openid = getOpenid(userLoginDTO.getCode());
        //判断openid是否获取到(是否为空),如果为空,说明没有该微信用户,抛出异常
        if (openid == null || openid.isEmpty()) {
            throw new LoginFailedException(MessageConstant.LOGIN_FAILED);//登录失败
        }
        //判断当前微信用户是否为新用户(根据openid向数据库中查询)
        User user = userMapper.getUserByOpenid(openid);
        //如果是新用户(判断user是否为空),自动完成注册
        if (user == null) {
            user = User.builder()
                    .openid(openid)
                    .createTime(LocalDateTime.now())
                    .build();
            userMapper.insert(user);//插入新用户,需要主键返回,因为生成令牌需要id
        }
        //返回这个用户对象
        return user;
    }

    //根据userLoginDTO中的校验码获取openid
    private String getOpenid(String code) {
        //调用微信接口服务(使用HttpClient),获取当前微信用户的openid
        Map<String, String> map = new HashMap<String, String>();
        map.put("appid", weChatProperties.getAppid());//小程序ID
        map.put("secret", weChatProperties.getSecret());//小程序密钥
        map.put("js_code", code);//微信用户校验码
        map.put("grant_type", "authorization_code");//授权类型
        String response = HttpClientUtil.doGet(WX_LOGIN, map);//发送请求,并接收响应结果(JSON形式)
        JSONObject jsonObject = JSON.parseObject(response);//解析json字符串,转换为JSONObject对象
        return jsonObject.getString("openid");
    }
}
