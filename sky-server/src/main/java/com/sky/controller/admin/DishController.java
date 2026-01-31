package com.sky.controller.admin;

import com.sky.dto.DishDTO;
import com.sky.dto.DishPageQueryDTO;
import com.sky.result.PageResult;
import com.sky.result.Result;
import com.sky.service.DishService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 菜品管理
 */
@Slf4j
@RestController
@RequestMapping("/admin/dish")
public class DishController {

    @Autowired
    private DishService dishService;

    /**
     * 新增菜品及口味
     *
     * @param dishDTO
     * @return
     */
    @PostMapping
    public Result addDishAndFlavor(@RequestBody DishDTO dishDTO) {
        log.info("新增菜品:{}", dishDTO);
        dishService.addDishAndFlavor(dishDTO);
        return Result.success();
    }


    /**
     * 分页查询菜品,这个分页查询涉及多表查询,需要重点学习!!!
     *
     * @param dishPageQueryDTO
     * @return
     */
    @GetMapping("/page")
    public Result<PageResult> dishPage(DishPageQueryDTO dishPageQueryDTO) {
        log.info("菜品分页查询:{}", dishPageQueryDTO);
        PageResult pageResult = dishService.dishPage(dishPageQueryDTO);
        return Result.success(pageResult);
    }

    /**
     * 批量删除菜品,有多个相同类型的请求参数时,使用集合List接受,并使用@RequestParam注解标识(不是@RequestBody别记混了!!!)
     * 注解@RequestParam也被用来设置方法形参的默认值,使其能映射到请求参数
     *
     * @param ids
     * @return
     */
    @DeleteMapping
    public Result<Object> deleteDishAndFlavor(@RequestParam List<Long> ids) {
        log.info("批量删除菜品:{}", ids);
        dishService.deleteDishAndFlavor(ids);
        return Result.success();
    }
}
