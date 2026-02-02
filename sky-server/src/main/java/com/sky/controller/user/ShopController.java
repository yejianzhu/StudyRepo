package com.sky.controller.user;

import com.sky.constant.StatusConstant;
import com.sky.result.Result;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController("userShopController")//用户端的店铺控制类加入IOC容器,与管理端端的IOC店铺控制类重名,需要起别名
@RequestMapping("/user/shop")
public class ShopController {

    public static final String KEY = "shop_status";//常量

    @Autowired
    private RedisTemplate<String, Integer> redisTemplate;

    /**
     * 获取店铺营业状态
     *
     * @return
     */
    @GetMapping("/status")
    public Result<Integer> getShopStatus() {
        Integer shopStatus = redisTemplate.opsForValue().get(KEY);
        log.info("获取店铺营业状态:{}", shopStatus.equals(StatusConstant.ENABLE) ? "营业中" : "打烊中");
        return Result.success(shopStatus);
    }
}
