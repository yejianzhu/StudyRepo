package com.sky.controller.admin;

import com.sky.constant.StatusConstant;
import com.sky.result.Result;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController("adminShopController")//管理端的店铺控制类加入IOC容器,与用户端的IOC店铺控制类重名,需要起别名
@RequestMapping("/admin/shop")
public class ShopController {
    public static final String KEY = "shop_status";//常量

    @Autowired
    private RedisTemplate<String, Integer> redisTemplate;

    /**
     * 将店铺营业状态保存到Redis中
     *
     * @param status
     * @return
     */
    @PutMapping("/{status}")
    public Result setShopStatus(@PathVariable Integer status) {
        log.info("设置店铺营业状态:{}", status.equals(StatusConstant.ENABLE) ? "营业中" : "打烊中");
        redisTemplate.opsForValue().set(KEY, status);
        return Result.success();
    }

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
