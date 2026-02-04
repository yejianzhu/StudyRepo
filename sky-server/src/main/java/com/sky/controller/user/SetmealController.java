package com.sky.controller.user;

import com.sky.entity.Setmeal;
import com.sky.result.Result;
import com.sky.service.SetmealService;
import com.sky.vo.DishItemVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Slf4j
@RestController("userSetmealController")
@RequestMapping("/user/setmeal")
public class SetmealController {
    @Autowired
    private SetmealService setmealService;

    /**
     * 根据分类id查询套餐集合
     *
     * @param categoryId
     * @return
     */
    @GetMapping("/list")
    public Result<List<Setmeal>> getSetmealListByCategoryId(Long categoryId) {
        log.info("根据分类id查询套餐集合:{}", categoryId);
        List<Setmeal> setmealList = setmealService.getSetmealListByCategoryId(categoryId);
        return Result.success(setmealList);
    }


    /**
     * 根据套餐id查询包含的菜品
     *
     * @param id
     * @return
     */
    @GetMapping("/dish/{id}")
    public Result<List<DishItemVO>> getDishItemsBySetmealId(@PathVariable Long id) {
        log.info("根据套餐id查询包含的菜品:{}", id);
        List<DishItemVO> dishItemVOList = setmealService.getDishItemsBySetmealId(id);
        return Result.success(dishItemVOList);
    }
}
